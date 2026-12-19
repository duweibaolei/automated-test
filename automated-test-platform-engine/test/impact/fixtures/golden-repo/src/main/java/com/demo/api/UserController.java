package com.demo.api;

import com.demo.service.UserService;

/**
 * 用户接口控制器样本
 */
public class UserController {

    private final UserService userService = new UserService();

    public String listUsers() {
        return userService.listUsers();
    }
}
