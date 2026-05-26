package com.servlet;

import com.dto.DetectionAlarmRequest;
import com.model.AlarmRecord;
import com.service.AlarmService;
import com.util.ResponseUtil;
import com.util.ServiceFactory;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class DetectionAlarmServlet extends HttpServlet {

    private AlarmService alarmService;

    @Override
    public void init() throws ServletException {
        alarmService = ServiceFactory.getInstance(getServletContext()).getAlarmService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            DetectionAlarmRequest req = ResponseUtil.readJson(request, DetectionAlarmRequest.class);
            AlarmRecord alarm = alarmService.createDetectedAlarm(
                    req.getUserId(),
                    req.getDeviceName(),
                    req.getFrameNo(),
                    req.getClipPath(),
                    req.getLeakRegion(),
                    req.getConfidence(),
                    req.getEstimatedEmissionKgPerHour(),
                    req.getEmissionUncertaintyKgPerHour(),
                    req.getQuantDetail(),
                    req.getFrames()
            );
            ResponseUtil.writeSuccess(response, "检测报警写入成功", alarm);
        } catch (IllegalArgumentException e) {
            ResponseUtil.writeFail(response, 400, e.getMessage());
        }
    }
}
