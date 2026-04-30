package com.servlet;

import com.dto.RegisterRequest;
import com.model.User;
import com.service.AuthService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class RegisterServlet extends HttpServlet {

    private AuthService authService;

    @Override
    public void init() throws ServletException {
        authService = ServiceFactory.getInstance(getServletContext()).getAuthService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Access-Control-Allow-Origin", "*");
        try {
            RegisterRequest req = ResponseUtil.readJson(request, RegisterRequest.class);
            User user = authService.register(req.getUsername(), req.getPassword());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("userId", user.getId());
            data.put("username", user.getUsername());
            ResponseUtil.writeSuccess(response, "注册成功", data);
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 400, e.getMessage());
        }
    }

    @Override
    protected void doOptions(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type");
        response.setStatus(HttpServletResponse.SC_OK);
    }
}
