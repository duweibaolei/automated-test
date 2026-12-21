package com.dwl.common.constant.system;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 审计日志常量，统一维护审计记录的兜底值、字段限制与目标 ID 提取候选方法。
 *
 * @Author ByDWL
 */
public final class AuditConstant {

    /**
     * 失败原因最大长度
     */
    public static final int MAX_ERROR_MESSAGE_LENGTH = 500;
    /**
     * 目标 ID 反射候选方法
     */
    public static final String[] TARGET_ID_GETTERS = {"getUsername", "getName", "getId", "getCaseId"};

    private AuditConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}