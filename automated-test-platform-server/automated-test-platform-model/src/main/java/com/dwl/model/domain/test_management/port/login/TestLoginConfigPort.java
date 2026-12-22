package com.dwl.model.domain.test_management.port.login;

import java.util.Optional;

/**
 * 目标系统登录配置端口
 * <p>
 * 用例生成与执行派发通过该端口读取字典中的登录配置与测试账号，
 * 不直接依赖系统域的字典仓储或 Mapper
 *
 * @Author ByDWL
 */
public interface TestLoginConfigPort {

    /**
     * 读取当前生效的登录配置
     *
     * @return 登录配置，字典未配置或配置不合法时返回空
     */
    Optional<TestLoginConfig> load();
}
