package com.servlet;

import com.dto.DeviceDetectionSelectionRequest;
import com.dto.VideoDetectionConfigResponse;
import com.service.VideoDetectionService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class VideoDetectionServlet extends HttpServlet {

    private VideoDetectionService videoDetectionService;

    @Override
    public void init() throws ServletException {
        videoDetectionService = ServiceFactory.getInstance(getServletContext()).getVideoDetectionService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ResponseUtil.writeSuccess(response, "获取检测配置成功", videoDetectionService.getConfig());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            DeviceDetectionSelectionRequest req = ResponseUtil.readJson(request, DeviceDetectionSelectionRequest.class);
            VideoDetectionConfigResponse config = videoDetectionService.selectDevice(req.getDeviceId());
            ResponseUtil.writeSuccess(response, "切换检测设备成功", config);
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 400, e.getMessage());
        }
    }
}
