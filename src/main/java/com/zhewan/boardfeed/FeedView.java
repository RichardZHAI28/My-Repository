package com.zhewan.boardfeed;

import cn.elibot.robot.plugin.contribution.task.SwingTaskNodeView;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

final class FeedView implements SwingTaskNodeView<FeedNode> {
    private final JButton wait = new JButton();
    private final JButton direction = new JButton();
    private final JLabel status = new JLabel();
    private FeedNode selected;

    @Override
    public void buildUI(JPanel panel, FeedNode node) {
        refresh(node);
        panel.setLayout(new FlowLayout(FlowLayout.LEFT));
        wait.addActionListener(event -> teach("wait"));
        direction.addActionListener(event -> teach("direction"));
        JButton load = new JButton("导入标定文件");
        load.addActionListener(event -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
                try {
                    Path file = chooser.getSelectedFile().toPath();
                    if (Files.size(file) > 16384) {
                        throw new IllegalArgumentException("标定文件过大");
                    }
                    selected.importCalibration(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
                    refresh(selected);
                } catch (IOException | IllegalArgumentException ex) {
                    JOptionPane.showMessageDialog(panel, ex.getMessage(), "导入失败", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        panel.add(wait);
        panel.add(direction);
        panel.add(load);
        panel.add(status);
    }

    private void teach(String key) {
        FeedNode node = selected;
        node.teach(key, () -> {
            if (selected == node) refresh(node);
        });
    }

    void refresh(FeedNode node) {
        selected = node;
        wait.setText(node.hasPoint("wait") ? "等待点已示教 · 重设" : "示教等待点");
        direction.setText(node.hasPoint("direction") ? "方向点已示教 · 重设" : "示教方向点");
        status.setText(node.status());
    }
}
