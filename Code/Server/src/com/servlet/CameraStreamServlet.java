package com.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.util.ResponseUtil;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * 摄像头实时图像服务 Servlet
 * 提供最新采集的摄像头帧
 */
public class CameraStreamServlet extends HttpServlet {

    private String uploadsDir;

    @Override
    public void init() throws ServletException {
        uploadsDir = getServletContext().getRealPath("/uploads");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        
        if (action == null || action.isEmpty()) {
            action = "image";
        }
        
        switch (action) {
            case "image":
                // 获取最新摄像头帧
                getLatestFrame(request, response);
                break;
            case "meta":
                // 获取摄像头元数据
                getMetadata(request, response);
                break;
            case "status":
                // 获取摄像头状态
                getCameraStatus(request, response);
                break;
            default:
                try {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    ResponseUtil.writeJson(response, 
                        createErrorResponse("未知的 action 参数: " + action));
                } catch (IOException e) {
                    System.err.println("写入响应失败: " + e.getMessage());
                }
        }
    }
    
    /**
     * 获取最新摄像头帧图像
     */
    private void getLatestFrame(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        File latestFrame = new File(uploadsDir, "latest.jpg");
        
        if (!latestFrame.exists() || !latestFrame.isFile()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            response.setContentType("application/json; charset=utf-8");
            try {
                ResponseUtil.writeJson(response, 
                    createErrorResponse("摄像头暂无图像，请确保摄像头采集脚本正在运行"));
            } catch (IOException e) {
                System.err.println("写入响应失败: " + e.getMessage());
            }
            return;
        }
        
        try {
            // 设置响应头
            response.setContentType("image/jpeg");
            response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            response.setHeader("Pragma", "no-cache");
            response.setHeader("Expires", "0");
            response.setContentLength((int) latestFrame.length());
            
            // 流式传输图像
            try (InputStream in = new FileInputStream(latestFrame);
                 OutputStream out = response.getOutputStream()) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
                out.flush();
            }
        } catch (IOException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            System.err.println("读取摄像头图像失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取摄像头元数据
     */
    private void getMetadata(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        File metaFile = new File(uploadsDir, "latest_meta.json");
        
        if (!metaFile.exists() || !metaFile.isFile()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            try {
                ResponseUtil.writeJson(response,
                    createErrorResponse("摄像头元数据不可用"));
            } catch (IOException e) {
                System.err.println("写入响应失败: " + e.getMessage());
            }
            return;
        }
        
        try {
            // 读取元数据 JSON 文件
            String metaContent = new String(Files.readAllBytes(metaFile.toPath()), "utf-8");
            response.setContentType("application/json; charset=utf-8");
            response.getWriter().write(metaContent);
        } catch (IOException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            try {
                ResponseUtil.writeJson(response,
                    createErrorResponse("读取元数据失败: " + e.getMessage()));
            } catch (IOException ex) {
                System.err.println("写入响应失败: " + ex.getMessage());
            }
        }
    }
    
    /**
     * 获取摄像头状态
     */
    private void getCameraStatus(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        Map<String, Object> data = new HashMap<>();
        
        File latestFrame = new File(uploadsDir, "latest.jpg");
        File metaFile = new File(uploadsDir, "latest_meta.json");
        
        boolean isRunning = latestFrame.exists() && metaFile.exists();
        data.put("running", isRunning);
        data.put("latestFrameExists", latestFrame.exists());
        data.put("lastUpdateTime", latestFrame.exists() ? latestFrame.lastModified() : 0);
        
        if (metaFile.exists()) {
            try {
                String metaContent = new String(Files.readAllBytes(metaFile.toPath()), "utf-8");
                // 这里可以解析 JSON 并提取有用的信息
                data.put("metadata", metaContent);
            } catch (IOException e) {
                data.put("metadataError", e.getMessage());
            }
        }
        
        data.put("message", isRunning ? "摄像头正常运行" : "摄像头脚本未运行");
        
        try {
            ResponseUtil.writeJson(response, data);
        } catch (IOException e) {
            System.err.println("写入响应失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建错误响应
     */
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("code", -1);
        response.put("message", message);
        return response;
    }
}
