package com.servlet;

import com.service.AlarmService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class AlarmListServlet extends HttpServlet {

    private AlarmService alarmService;

    @Override
    public void init() throws ServletException {
        alarmService = ServiceFactory.getInstance(getServletContext()).getAlarmService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ResponseUtil.writeSuccess(response, "获取报警记录成功", alarmService.listAlarms());
    }
}
