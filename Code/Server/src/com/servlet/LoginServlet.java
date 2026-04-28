package com.servlet;

import com.dto.LoginRequest;
import com.model.User;
import com.service.AuthService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class LoginServlet extends HttpServlet {

    private AuthService authService;

    @Override
    public void init() throws ServletException {
        authService = ServiceFactory.getInstance(getServletContext()).getAuthService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            LoginRequest req = ResponseUtil.readJson(request, LoginRequest.class);
            User user = authService.login(req.getUsername(), req.getPassword());
            HttpSession session = request.getSession(true);
            session.setAttribute("userId", user.getId());
            session.setAttribute("username", user.getUsername());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("userId", user.getId());
            data.put("username", user.getUsername());
            data.put("token", session.getId());
            ResponseUtil.writeSuccess(response, "登录成功", data);
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 400, e.getMessage());
        }
    }
}
