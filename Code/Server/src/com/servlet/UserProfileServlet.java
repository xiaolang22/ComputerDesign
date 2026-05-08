package com.servlet;

import com.dto.UserProfileUpdateRequest;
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

public class UserProfileServlet extends HttpServlet {

    private AuthService authService;

    @Override
    public void init() throws ServletException {
        authService = ServiceFactory.getInstance(getServletContext()).getAuthService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            HttpSession session = request.getSession(false);
            Long userId = getSessionUserId(session);
            User user = authService.getUserById(userId);
            ResponseUtil.writeSuccess(response, "获取用户资料成功", buildUserData(user));
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 401, e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            HttpSession session = request.getSession(false);
            Long userId = getSessionUserId(session);
            UserProfileUpdateRequest req = ResponseUtil.readJson(request, UserProfileUpdateRequest.class);
            User user = authService.updateProfile(userId, req.getUsername(), req.getPassword());
            session.setAttribute("username", user.getUsername());
            ResponseUtil.writeSuccess(response, "用户资料更新成功", buildUserData(user));
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 400, e.getMessage());
        }
    }

    private Long getSessionUserId(HttpSession session) {
        if (session == null) {
            throw new IllegalArgumentException("用户未登录");
        }
        Object userId = session.getAttribute("userId");
        if (!(userId instanceof Long)) {
            throw new IllegalArgumentException("用户未登录");
        }
        return (Long) userId;
    }

    private Map<String, Object> buildUserData(User user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("userId", user.getId());
        data.put("username", user.getUsername());
        data.put("password", user.getPassword());
        return data;
    }
}
