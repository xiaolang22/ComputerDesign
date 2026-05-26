package com.servlet;

import com.dto.DeviceConfigUpdateRequest;
import com.service.DeviceService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class DeviceServlet extends HttpServlet {

    private DeviceService deviceService;

    @Override
    public void init() throws ServletException {
        deviceService = ServiceFactory.getInstance(getServletContext()).getDeviceService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ResponseUtil.writeSuccess(response, "获取设备列表成功", deviceService.listDevices());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            DeviceConfigUpdateRequest req = ResponseUtil.readJson(request, DeviceConfigUpdateRequest.class);
            ResponseUtil.writeSuccess(
                    response,
                    "设备参数更新成功",
                    deviceService.updateDeviceConfig(
                            req.getDeviceId(),
                            req.getConsecutiveFrameThreshold(),
                            req.getConfidenceThreshold(),
                            req.getAlarmIntervalSeconds(),
                            req.getPixelSizeMeters(),
                            req.getWindSpeedMetersPerSecond(),
                            req.getWindSpeedStdMetersPerSecond(),
                            req.getFetchUncertaintyFraction(),
                            req.getPpmmScale(),
                            req.getPpmmOffset(),
                            req.getQuantMinConfidence()
                    )
            );
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 400, e.getMessage());
        }
    }
}
