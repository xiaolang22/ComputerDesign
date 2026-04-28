package com.util;

import com.dao.AlarmDao;
import com.dao.AlarmReviewDao;
import com.dao.DeviceDao;
import com.dao.UserDao;
import com.service.AlarmService;
import com.service.AuthService;
import com.service.DetectionService;
import com.service.DeviceService;
import com.service.VideoDetectionService;
import jakarta.servlet.ServletContext;

public class ServiceFactory {

    private static final String KEY = ServiceFactory.class.getName();

    private final AuthService authService;
    private final DeviceService deviceService;
    private final AlarmService alarmService;
    private final VideoDetectionService videoDetectionService;

    private ServiceFactory(String dataDir, String uploadsDir) {
        UserDao userDao = new UserDao(dataDir);
        DeviceDao deviceDao = new DeviceDao(dataDir);
        AlarmDao alarmDao = new AlarmDao(dataDir);
        AlarmReviewDao reviewDao = new AlarmReviewDao(dataDir);

        this.authService = new AuthService(userDao);
        this.deviceService = new DeviceService(deviceDao, uploadsDir);
        this.alarmService = new AlarmService(alarmDao, reviewDao);
        this.videoDetectionService = new VideoDetectionService(uploadsDir, this.deviceService);
    }

    public static synchronized ServiceFactory getInstance(ServletContext ctx) {
        ServiceFactory factory = (ServiceFactory) ctx.getAttribute(KEY);
        if (factory == null) {
            String dataDir = ctx.getRealPath("/data");
            String uploadsDir = ctx.getRealPath("/uploads");
            factory = new ServiceFactory(dataDir, uploadsDir);
            ctx.setAttribute(KEY, factory);
        }
        return factory;
    }

    public AuthService getAuthService() { return authService; }
    public DeviceService getDeviceService() { return deviceService; }
    public AlarmService getAlarmService() { return alarmService; }
    public VideoDetectionService getVideoDetectionService() { return videoDetectionService; }
}
