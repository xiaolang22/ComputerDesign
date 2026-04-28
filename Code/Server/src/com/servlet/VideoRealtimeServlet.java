package com.servlet;

import com.dto.RealtimePayload;
import com.service.VideoDetectionService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class VideoRealtimeServlet extends HttpServlet {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private VideoDetectionService videoDetectionService;

    @Override
    public void init() throws ServletException {
        videoDetectionService = ServiceFactory.getInstance(getServletContext()).getVideoDetectionService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        RealtimePayload payload = new RealtimePayload(
                LocalDateTime.now().format(FMT),
                "USB-CAM-01",
                videoDetectionService.buildStreamUrlForCurrentVideo(),
                List.of()
        );
        ResponseUtil.writeSuccess(response, "获取实时视频数据成功", payload);
    }
}
