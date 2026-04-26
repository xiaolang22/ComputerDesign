package com.dao;

import com.google.gson.reflect.TypeToken;
import com.model.User;
import com.util.IdGenerator;
import com.util.JsonFileUtil;
import java.lang.reflect.Type;
import java.util.List;

public class UserDao {

    private final String filePath;
    private final IdGenerator idGen = new IdGenerator(1);
    private static final Type LIST_TYPE = new TypeToken<List<User>>() {}.getType();

    public UserDao(String dataDir) {
        this.filePath = dataDir + "/users.json";
        initIdGen();
    }

    private void initIdGen() {
        List<User> users = findAll();
        for (User u : users) {
            idGen.setIfGreater(u.getId());
        }
    }

    public synchronized List<User> findAll() {
        return JsonFileUtil.readList(filePath, LIST_TYPE);
    }

    public synchronized User findByUsername(String username) {
        return findAll().stream()
                .filter(u -> u.getUsername().equals(username))
                .findFirst().orElse(null);
    }

    public synchronized User save(User user) {
        List<User> users = findAll();
        if (user.getId() == null) {
            user.setId(idGen.next());
        }
        users.add(user);
        JsonFileUtil.writeList(filePath, users);
        return user;
    }
}
