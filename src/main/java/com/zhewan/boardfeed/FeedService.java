package com.zhewan.boardfeed;

import cn.elibot.robot.plugin.contribution.task.*;
import java.util.Locale;

final class FeedService implements SwingTaskNodeService<FeedNode, FeedView> {
    @Override public String getId() { return "com.zhewan.boardfeed"; }
    @Override public String getTypeName(Locale locale) { return "送板"; }

    @Override
    public void configureContribution(TaskNodeFeatures features) {
        features.setChildrenAllowed(false);
        features.setUserInsertable(true);
        features.setPlaceHolderRequired(false);
    }

    @Override
    public FeedView createView(TaskNodeViewApiProvider api) {
        return new FeedView();
    }

    @Override
    public FeedNode createNode(TaskApiProvider api, TaskNodeDataModelWrapper model, boolean loading) {
        return new FeedNode(api, model);
    }
}
