package com.dao;

import com.google.gson.reflect.TypeToken;
import com.model.Device;
import com.util.JsonFileUtil;
import java.lang.reflect.Type;
import java.util.List;

public class DeviceDao {

    private final String filePath;
    private static final Type LIST_TYPE = new TypeToken<List<Device>>() {}.getType();

    public DeviceDao(String dataDir) {
        this.filePath = dataDir + "/devices.json";
    }

    public List<Device> findAll() {
        return JsonFileUtil.readList(filePath, LIST_TYPE);
    }
}
