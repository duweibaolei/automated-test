package com.demo.service;

import com.demo.repo.UserRepository;

/**
 * 用户服务样本
 */
public class UserService {

    // import com.demo.comment.IgnoredService;
    private final UserRepository userRepository;
    private final String note = "import com.demo.string.IgnoredService;";

    public UserService() {
        this.userRepository = new UserRepository();
    }

    public String listUsers() {
        return userRepository.findAll();
    }

    public void saveUser(String name) {
        userRepository.save(name);
    }
}
