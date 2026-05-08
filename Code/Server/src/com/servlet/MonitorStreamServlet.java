package com.servlet;

import com.dto.VideoDetectionConfigResponse;
import com.service.VideoDetectionService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class MonitorStreamServlet extends HttpServlet {

    private VideoDetectionService videoDetectionService;

    @Override
    public void init() throws ServletException {
        videoDetectionService = ServiceFactory.getInstance(getServletContext()).getVideoDetectionService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        VideoDetectionConfigResponse config = videoDetectionService.getConfig();
        if (config == null || config.getStreamUrl() == null || config.getStreamUrl().isBlank()) {
            ResponseUtil.writeFail(response, 503, "当前没有可用实时视频流，请先在服务器端选择设备");
            return;
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("streamUrl", config.getStreamUrl());
        data.put("deviceName", config.getSelectedDeviceName());
        data.put("detectorOnline", config.isDetectorOnline());
        ResponseUtil.writeSuccess(response, "获取实时流地址成功", data);
    }
}
