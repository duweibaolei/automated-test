package com.demo.api;

import com.demo.api.UserController;

/**
 * 控制器测试样本，用于验证二层反向依赖
 */
public class UserControllerTest {

    public void testList() {
        new UserController().listUsers();
    }
}
