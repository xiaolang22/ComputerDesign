package com.service;

import com.dao.DeviceDao;
import com.model.Device;
import java.util.List;

public class DeviceService {

    private final DeviceDao deviceDao;

    public DeviceService(DeviceDao deviceDao) {
        this.deviceDao = deviceDao;
    }

    public List<Device> listDevices() {
        return deviceDao.findAll();
    }
}
