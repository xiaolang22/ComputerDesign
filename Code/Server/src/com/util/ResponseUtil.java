package com.util;

import com.dto.ApiResponse;
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

public class ResponseUtil {

    private static final Gson gson = JsonFileUtil.getGson();

    public static void writeJson(HttpServletResponse response, Object data) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        out.print(gson.toJson(data));
        out.flush();
    }

    public static <T> T readJson(HttpServletRequest request, Class<T> clazz) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return gson.fromJson(sb.toString(), clazz);
    }

    public static void writeSuccess(HttpServletResponse response, String message, Object data) throws IOException {
        writeJson(response, ApiResponse.ok(message, data));
    }

    public static void writeFail(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        writeJson(response, ApiResponse.fail(message));
    }
}
