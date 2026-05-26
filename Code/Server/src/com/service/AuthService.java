package com.service;

import com.dao.UserDao;
import com.model.User;

public class AuthService {

    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User register(String username, String password) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("用户名和密码不能为空");
        }
        if (userDao.findByUsername(username) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }
        User user = new User(null, username, password);
        return userDao.save(user);
    }

    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("用户名和密码不能为空");
        }
        User user = userDao.findByUsername(username);
        if (user == null || !user.getPassword().equals(password)) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        return user;
    }

    public User getUserById(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        User user = userDao.findById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        return user;
    }

    public User updateProfile(Long userId, String username, String password) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        if (username == null || username.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("用户名和密码不能为空");
        }
        User currentUser = getUserById(userId);
        String normalizedUsername = username.trim();
        String normalizedPassword = password.trim();
        User userWithSameName = userDao.findByUsername(normalizedUsername);
        if (userWithSameName != null && !userWithSameName.getId().equals(userId)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        currentUser.setUsername(normalizedUsername);
        currentUser.setPassword(normalizedPassword);
        return userDao.update(currentUser);
    }
}
