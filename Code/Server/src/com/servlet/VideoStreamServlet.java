package com.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;

/**
 * 视频文件流式传输 Servlet
 * 支持 HTTP Range 请求，实现 HTML5 视频拖拽进度和跳转播放
 */
public class VideoStreamServlet extends HttpServlet {

    private String uploadsDir;

    @Override
    public void init() throws ServletException {
        uploadsDir = getServletContext().getRealPath("/uploads");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String videoName = request.getParameter("file");
        if (videoName == null || videoName.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("缺少 file 参数");
            return;
        }

        // 安全检查：防止目录穿越
        if (videoName.contains("..") || videoName.contains("/") || videoName.contains("\\")) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        File videoFile = new File(uploadsDir, videoName);
        if (!videoFile.exists() || !videoFile.isFile()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            response.getWriter().write("视频文件不存在: " + videoName);
            return;
        }

        String mimeType = getServletContext().getMimeType(videoName);
        if (mimeType == null) {
            // 根据扩展名推断 MIME 类型
            String lower = videoName.toLowerCase();
            if (lower.endsWith(".mp4")) mimeType = "video/mp4";
            else if (lower.endsWith(".avi")) mimeType = "video/x-msvideo";
            else if (lower.endsWith(".mov")) mimeType = "video/quicktime";
            else if (lower.endsWith(".mkv")) mimeType = "video/x-matroska";
            else mimeType = "application/octet-stream";
        }
        response.setContentType(mimeType);

        long fileLength = videoFile.length();
        String rangeHeader = request.getHeader("Range");

        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            try {
                String rangeValue = rangeHeader.substring("bytes=".length());
                long start;
                long end = fileLength - 1;

                if (rangeValue.startsWith("-")) {
                    start = fileLength - Long.parseLong(rangeValue.substring(1));
                    if (start < 0) start = 0;
                } else if (rangeValue.contains("-")) {
                    String[] parts = rangeValue.split("-", 2);
                    start = Long.parseLong(parts[0]);
                    if (parts.length > 1 && parts[1] != null && !parts[1].isEmpty()) {
                        end = Long.parseLong(parts[1]);
                    }
                    if (start > fileLength - 1) {
                        response.setStatus(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
                        response.setHeader("Content-Range", "bytes */" + fileLength);
                        return;
                    }
                } else {
                    start = 0;
                }

                long contentLength = end - start + 1;
                response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
                response.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileLength);
                response.setContentLengthLong(contentLength);
                response.setHeader("Accept-Ranges", "bytes");
                response.setHeader("Cache-Control", "no-cache");

                writeFileRange(videoFile, start, contentLength, response);
            } catch (NumberFormatException e) {
                writeFullFile(videoFile, response, fileLength);
            }
        } else {
            writeFullFile(videoFile, response, fileLength);
        }
    }

    private void writeFullFile(File file, HttpServletResponse response, long fileLength) throws IOException {
        response.setContentLengthLong(fileLength);
        response.setHeader("Accept-Ranges", "bytes");
        response.setHeader("Cache-Control", "no-cache");

        try (InputStream in = new FileInputStream(file);
             OutputStream out = response.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        }
    }

    private void writeFileRange(File file, long start, long length, HttpServletResponse response) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r");
             OutputStream out = response.getOutputStream()) {
            raf.seek(start);
            byte[] buffer = new byte[8192];
            long remaining = length;
            int bytesRead;

            while (remaining > 0) {
                int readLen = (int) Math.min(buffer.length, remaining);
                bytesRead = raf.read(buffer, 0, readLen);
                if (bytesRead == -1) break;
                out.write(buffer, 0, bytesRead);
                remaining -= bytesRead;
            }
        }
    }
}
