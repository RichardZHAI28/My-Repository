package com.zhewan.boardfeed;

import cn.elibot.robot.plugin.contribution.task.SwingTaskNodeService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

public final class Activator implements BundleActivator {
    private ServiceRegistration<SwingTaskNodeService> registration;

    @Override
    public void start(BundleContext context) {
        registration = context.registerService(SwingTaskNodeService.class, new FeedService(), null);
    }

    @Override
    public void stop(BundleContext context) {
        registration.unregister();
    }
}
