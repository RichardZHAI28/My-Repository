package com.zhewan.boardfeed;

import cn.elibot.robot.plugin.contribution.task.TaskApiProvider;
import cn.elibot.robot.plugin.contribution.task.TaskNodeContribution;
import cn.elibot.robot.plugin.contribution.task.TaskNodeDataModelWrapper;
import cn.elibot.robot.plugin.domain.robot.RobotMovementService;
import cn.elibot.robot.plugin.domain.robot.setposition.SetPositionCallback;
import cn.elibot.robot.plugin.domain.robot.setposition.SetPositionCompleteEvent;
import cn.elibot.robot.plugin.domain.script.ScriptWriter;
import cn.elibot.robot.plugin.domain.task.TaskExtensionNodeViewProvider;
import cn.elibot.robot.plugin.domain.value.Angle;
import cn.elibot.robot.plugin.domain.value.Length;
import cn.elibot.robot.plugin.domain.value.Pose;
import java.util.Locale;

final class FeedNode implements TaskNodeContribution {
    private final TaskApiProvider api;
    private final TaskNodeDataModelWrapper model;
    private FeedView view;

    FeedNode(TaskApiProvider api, TaskNodeDataModelWrapper model) {
        this.api = api;
        this.model = model;
    }

    @Override public String getTitle() { return "送板"; }
    @Override public String getDisplayOnTree(Locale locale) { return getTitle(); }
    @Override public void onViewClose() {}
    @Override public void onViewOpen() { if (view != null) view.refresh(this); }

    @Override
    public void setTaskNodeContributionViewProvider(TaskExtensionNodeViewProvider provider) {
        view = (FeedView) provider.get();
    }

    void teach(String key, Runnable refresh) {
        api.getConfigurationApi().getRobotMovementService().requestUserToSetPosition(
                new RobotMovementService.ViewState(), new SetPositionCallback() {
                    @Override
                    public void onComplete(SetPositionCompleteEvent event) {
                        Pose pose = event.getTCPPose();
                        if (pose != null) {
                            api.getUndoRedoManager().recordChanges(() -> model.setPose(key, pose));
                            refresh.run();
                        }
                    }
                });
    }

    boolean hasPoint(String key) {
        return model.getPose(key) != null;
    }

    void importCalibration(String contents) {
        FeedScript.parse(contents);
        api.getUndoRedoManager().recordChanges(() -> model.setString("calibration", contents));
    }

    String status() {
        try {
            arguments();
            return "配置完成";
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    @Override
    public boolean isDefined() {
        try {
            arguments();
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    @Override
    public void generateScript(ScriptWriter writer) {
        String script;
        try {
            script = FeedScript.BODY + "\nzw_board_feed(" + arguments() + ")";
        } catch (IllegalArgumentException ex) {
            script = "textmsg(\"Board feed configuration incomplete\")\nhalt()";
        }
        writer.appendMultiLines(script);
    }

    private String arguments() {
        Pose wait = model.getPose("wait");
        Pose direction = model.getPose("direction");
        if (wait == null || direction == null) {
            throw new IllegalArgumentException("请示教等待点和方向点");
        }
        return FeedScript.arguments(wait.toArray(Length.Unit.M, Angle.Unit.RAD),
                direction.toArray(Length.Unit.M, Angle.Unit.RAD), model.getString("calibration"));
    }
}
