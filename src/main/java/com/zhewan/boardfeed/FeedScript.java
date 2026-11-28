package com.zhewan.boardfeed;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Properties;
import java.util.stream.Collectors;

final class FeedScript {
    static final String BODY = readBody();

    static String arguments(double[] wait, double[] direction, String config) {
        double[] delta = new double[3];
        for (int i = 0; i < delta.length; i++) {
            delta[i] = direction[i] - wait[i];
        }
        double length = Math.hypot(Math.hypot(delta[0], delta[1]), delta[2]);
        if (!Double.isFinite(length) || Math.hypot(delta[0], delta[1]) < 0.0001) {
            throw new IllegalArgumentException("两点在基座 XY 平面的间距至少为 0.1 mm");
        }
        for (int i = 0; i < delta.length; i++) {
            delta[i] /= length;
        }
        return Arrays.toString(wait) + ", " + Arrays.toString(delta) + ", " + Arrays.toString(parse(config));
    }

    static double[] parse(String config) {
        if (config == null) {
            throw new IllegalArgumentException("请导入标定文件");
        }
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(config));
        } catch (IOException ex) {
            throw new IllegalArgumentException("无法读取标定文件", ex);
        }
        double threshold = positive(properties, "ready.mm");
        double[] left = ruler(properties, "left", threshold);
        double[] right = ruler(properties, "right", threshold);
        if (left[0] == right[0]) {
            throw new IllegalArgumentException("左右电子尺必须使用不同通道");
        }
        double cycles = positive(properties, "limit.cycles");
        double sign = read(properties, "rz.sign");
        if (cycles != Math.rint(cycles) || sign != 1 && sign != -1) {
            throw new IllegalArgumentException("limit.cycles 必须为正整数，rz.sign 必须为 +1 或 -1");
        }
        return new double[] {
            left[0], left[1], left[2], left[3], left[4],
            right[0], right[1], right[2], right[3], right[4],
            threshold, positive(properties, "step.mm"), positive(properties, "step.rz.deg"),
            positive(properties, "limit.mm"), positive(properties, "limit.rz.deg"), cycles,
            positive(properties, "rz.gain") * sign, positive(properties, "speed.mm.s") / 1000,
            positive(properties, "acceleration.mm.s2") / 1000,
            positive(properties, "wait.position.tolerance.mm") / 1000,
            Math.toRadians(positive(properties, "wait.rotation.tolerance.deg")),
            positive(properties, "step.minimum.mm")
        };
    }

    private static double[] ruler(Properties properties, String side, double threshold) {
        String channel = properties.getProperty(side + ".channel", "").trim();
        double[] volts = pair(properties, side + ".volts");
        double[] mm = pair(properties, side + ".mm");
        if ((!channel.equals("AI0") && !channel.equals("AI1"))
                || volts[0] < 0 || volts[0] > 10 || volts[1] < 0 || volts[1] > 10
                || volts[0] == volts[1]
                || threshold <= Math.min(mm[0], mm[1]) || threshold > Math.max(mm[0], mm[1])) {
            throw new IllegalArgumentException(side + " 电子尺通道、标定点或阈值无效");
        }
        return new double[] {channel.charAt(2) - '0', volts[0], volts[1], mm[0], mm[1]};
    }

    private static double[] pair(Properties properties, String key) {
        String[] parts = properties.getProperty(key, "").split(",", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException(key + " 需要两个标定值");
        }
        return new double[] {number(parts[0], key), number(parts[1], key)};
    }

    private static double positive(Properties properties, String key) {
        double value = read(properties, key);
        if (value <= 0) {
            throw new IllegalArgumentException(key + " 必须大于零");
        }
        return value;
    }

    private static double read(Properties properties, String key) {
        return number(properties.getProperty(key, ""), key);
    }

    private static double number(String value, String key) {
        try {
            double result = Double.parseDouble(value.trim());
            if (Double.isFinite(result)) {
                return result;
            }
        } catch (NumberFormatException ignored) {
            // Report the configuration key below.
        }
        throw new IllegalArgumentException(key + " 必须为有限数值");
    }

    private static String readBody() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                FeedScript.class.getResourceAsStream("/board-feed.script"), StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot load board-feed.script", ex);
        }
    }
}
