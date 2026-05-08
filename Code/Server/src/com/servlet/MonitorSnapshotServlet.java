package com.servlet;

import com.service.VideoDetectionService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MonitorSnapshotServlet extends HttpServlet {

    private VideoDetectionService videoDetectionService;

    @Override
    public void init() throws ServletException {
        videoDetectionService = ServiceFactory.getInstance(getServletContext()).getVideoDetectionService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String streamUrl = videoDetectionService.buildStreamUrlForSelectedDevice();
        if (streamUrl == null || streamUrl.isBlank()) {
            ResponseUtil.writeFail(response, 503, "未选择设备或检测服务未配置");
            return;
        }
        String snapshotUrl = streamUrl
                .replace("/detect/stream?", "/detect/snapshot?")
                .replaceAll("&consecutiveFrames=[^&]*", "")
                .replaceAll("&confidenceThreshold=[^&]*", "")
                .replaceAll("&alarmIntervalSeconds=[^&]*", "");

        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(snapshotUrl).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(10000);
            int code = conn.getResponseCode();
            if (code != 200) {
                ResponseUtil.writeFail(response, 502, "检测服务返回错误: " + code);
                return;
            }
            try (InputStream in = conn.getInputStream()) {
                String body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().print("{\"success\":true,\"message\":\"快照获取成功\",\"data\":" + body + "}");
            }
        } catch (IOException e) {
            ResponseUtil.writeFail(response, 503, "检测服务不可达，请确认 Python 服务已启动");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
