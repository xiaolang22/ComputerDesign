package com.servlet;

import com.service.AlarmService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class AlarmMockServlet extends HttpServlet {

    private AlarmService alarmService;

    @Override
    public void init() throws ServletException {
        alarmService = ServiceFactory.getInstance(getServletContext()).getAlarmService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String userIdParam = request.getParameter("userId");
        Long userId = 1L;
        if (userIdParam != null && !userIdParam.isEmpty()) {
            userId = Long.parseLong(userIdParam);
        }
        ResponseUtil.writeSuccess(response, "模拟报警生成成功", alarmService.createMockAlarm(userId));
    }
}
