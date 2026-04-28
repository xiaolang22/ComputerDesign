package com.servlet;

import com.dto.DetectionResult;
import com.service.DetectionService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 视频检测 API Servlet
 * GET  /api/detect?video=xxx  — 触发检测并返回结果（若已缓存则直接返回）
 * GET  /api/detect/videos     — 列出可用的视频文件
 * GET  /api/detect/status?video=xxx — 查询检测状态
 */
public class DetectionServlet extends HttpServlet {

    private DetectionService detectionService;

    @Override
    public void init() throws ServletException {
        detectionService = ServiceFactory.getInstance(getServletContext()).getDetectionService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String pathInfo = request.getServletPath();

        try {
            if ("/api/detect/videos".equals(pathInfo)) {
                handleListVideos(response);
            } else if ("/api/detect/status".equals(pathInfo)) {
                handleStatus(request, response);
            } else {
                // 默认: /api/detect
                handleDetect(request, response);
            }
        } catch (Exception e) {
            ResponseUtil.writeFail(response, 500, "检测服务异常: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }

    /**
     * 列出 uploads 下的所有视频文件
     */
    private void handleListVideos(HttpServletResponse response) throws IOException {
        try {
            List<String> videos = detectionService.listVideos();
            // 同时返回每个视频的检测状态
            List<Map<String, Object>> videoList = new java.util.ArrayList<>();
            for (String v : videos) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", v);
                item.put("status", detectionService.getStatus(v));
                videoList.add(item);
            }
            ResponseUtil.writeSuccess(response, "获取视频列表成功", videoList);
        } catch (Exception e) {
            ResponseUtil.writeFail(response, 500, "获取视频列表失败: " + e.getMessage());
        }
    }

    /**
     * 查询指定视频的检测状态
     */
    private void handleStatus(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String videoName = request.getParameter("video");
        if (videoName == null || videoName.trim().isEmpty()) {
            ResponseUtil.writeFail(response, 400, "缺少 video 参数");
            return;
        }
        String status = detectionService.getStatus(videoName);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("video", videoName);
        data.put("status", status);
        ResponseUtil.writeSuccess(response, "查询成功", data);
    }

    /**
     * 运行检测并返回结果（同步，可能会耗时）
     */
    private void handleDetect(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String videoName = request.getParameter("video");
        if (videoName == null || videoName.trim().isEmpty()) {
            ResponseUtil.writeFail(response, 400, "缺少 video 参数");
            return;
        }

        try {
            DetectionResult result = detectionService.detect(videoName);
            ResponseUtil.writeSuccess(response, "检测完成", result);
        } catch (Exception e) {
            ResponseUtil.writeFail(response, 500, "检测失败: " + e.getMessage());
        }
    }
}
