package com.dwl.web.system.resource;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.web.system.action.SystemActionRequest;

/**
 * 系统资源处理器
 * <p>
 * 每种资源只维护自身查询、写入分支和权限编码，由统一动作提供器查找并调用。
 *
 * @Author ByDWL
 */
public interface SystemResourceHandler {

    /**
     * 获取资源名称
     *
     * @return 资源编码
     */
    String resource();

    /**
     * 获取查询权限码，空值表示登录即可访问
     *
     * @return 读取权限码
     */
    default String readAuthority() {
        return null;
    }

    /**
     * 获取写入权限码，空值表示不开放写操作
     *
     * @return 写入权限码
     */
    default String writeAuthority() {
        return null;
    }

    /**
     * 执行资源查询
     *
     * @param request 动作请求
     * @return 业务数据
     */
    Object query(SystemActionRequest request);

    /**
     * 执行资源写操作
     *
     * @param request 动作请求
     * @return 业务数据
     */
    default Object command(SystemActionRequest request) {
        throw new BusinessException(ErrorCode.BAD_REQUEST, "资源不支持写操作：" + resource());
    }
}
