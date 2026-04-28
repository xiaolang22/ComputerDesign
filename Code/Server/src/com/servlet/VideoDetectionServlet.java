package com.servlet;

import com.dto.VideoDetectionConfigResponse;
import com.dto.VideoSelectionRequest;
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
            VideoSelectionRequest req = ResponseUtil.readJson(request, VideoSelectionRequest.class);
            VideoDetectionConfigResponse config = videoDetectionService.selectVideo(req.getVideoName());
            ResponseUtil.writeSuccess(response, "切换检测视频成功", config);
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 400, e.getMessage());
        }
    }
}
