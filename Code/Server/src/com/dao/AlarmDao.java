package com.dao;

import com.google.gson.reflect.TypeToken;
import com.model.AlarmRecord;
import com.util.IdGenerator;
import com.util.JsonFileUtil;
import java.lang.reflect.Type;
import java.util.List;

public class AlarmDao {

    private final String filePath;
    private final IdGenerator idGen = new IdGenerator(1);
    private static final Type LIST_TYPE = new TypeToken<List<AlarmRecord>>() {}.getType();

    public AlarmDao(String dataDir) {
        this.filePath = dataDir + "/alarms.json";
        initIdGen();
    }

    private void initIdGen() {
        List<AlarmRecord> alarms = findAll();
        for (AlarmRecord a : alarms) {
            idGen.setIfGreater(a.getId());
        }
    }

    public synchronized List<AlarmRecord> findAll() {
        return JsonFileUtil.readList(filePath, LIST_TYPE);
    }

    public synchronized AlarmRecord findById(Long id) {
        return findAll().stream()
                .filter(a -> a.getId().equals(id))
                .findFirst().orElse(null);
    }

    public synchronized AlarmRecord save(AlarmRecord alarm) {
        List<AlarmRecord> alarms = findAll();
        if (alarm.getId() == null) {
            alarm.setId(idGen.next());
        }
        alarms.add(alarm);
        JsonFileUtil.writeList(filePath, alarms);
        return alarm;
    }

    public synchronized void update(AlarmRecord updated) {
        List<AlarmRecord> alarms = findAll();
        for (int i = 0; i < alarms.size(); i++) {
            if (alarms.get(i).getId().equals(updated.getId())) {
                alarms.set(i, updated);
                break;
            }
        }
        JsonFileUtil.writeList(filePath, alarms);
    }
}
