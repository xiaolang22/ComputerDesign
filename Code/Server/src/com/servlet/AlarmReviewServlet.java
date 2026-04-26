package com.servlet;

import com.dto.ReviewRequest;
import com.model.AlarmReview;
import com.service.AlarmService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class AlarmReviewServlet extends HttpServlet {

    private AlarmService alarmService;

    @Override
    public void init() throws ServletException {
        alarmService = ServiceFactory.getInstance(getServletContext()).getAlarmService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            String alarmIdParam = request.getParameter("alarmId");
            if (alarmIdParam == null || alarmIdParam.isEmpty()) {
                ResponseUtil.writeFail(response, 400, "缺少 alarmId 参数");
                return;
            }
            Long alarmId = Long.parseLong(alarmIdParam);
            ReviewRequest req = ResponseUtil.readJson(request, ReviewRequest.class);
            if (req.getUserId() == null) {
                ResponseUtil.writeFail(response, 400, "用户ID不能为空");
                return;
            }
            AlarmReview review = alarmService.reviewAlarm(
                    alarmId, req.getUserId(), req.isCorrect(), req.getComment());
            ResponseUtil.writeSuccess(response, "人工核验已提交", review);
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 400, e.getMessage());
        }
    }
}
