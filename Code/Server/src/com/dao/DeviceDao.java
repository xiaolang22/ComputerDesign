package com.dao;

import com.google.gson.reflect.TypeToken;
import com.model.Device;
import com.util.IdGenerator;
import com.util.JsonFileUtil;
import java.lang.reflect.Type;
import java.util.List;

public class DeviceDao {

    private final String filePath;
    private final IdGenerator idGen = new IdGenerator(1);
    private static final Type LIST_TYPE = new TypeToken<List<Device>>() {}.getType();

    public DeviceDao(String dataDir) {
        this.filePath = dataDir + "/devices.json";
        initIdGen();
    }

    private void initIdGen() {
        List<Device> devices = findAll();
        for (Device device : devices) {
            idGen.setIfGreater(device.getId());
        }
    }

    public synchronized List<Device> findAll() {
        return JsonFileUtil.readList(filePath, LIST_TYPE);
    }

    public synchronized Device findById(Long id) {
        return findAll().stream()
                .filter(device -> device.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public synchronized Device save(Device device) {
        List<Device> devices = findAll();
        if (device.getId() == null) {
            device.setId(idGen.next());
        }
        devices.add(device);
        JsonFileUtil.writeList(filePath, devices);
        return device;
    }

    public synchronized void update(Device updated) {
        List<Device> devices = findAll();
        for (int i = 0; i < devices.size(); i++) {
            if (devices.get(i).getId().equals(updated.getId())) {
                devices.set(i, updated);
                JsonFileUtil.writeList(filePath, devices);
                return;
            }
        }
        devices.add(updated);
        JsonFileUtil.writeList(filePath, devices);
    }
}
