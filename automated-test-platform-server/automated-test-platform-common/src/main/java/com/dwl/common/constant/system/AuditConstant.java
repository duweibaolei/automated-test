package com.dwl.common.constant.system;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;


/**
 * 审计日志常量，统一维护审计记录的兜底值和字段限制。
 *
 * @Author ByDWL
 */
@Schema(description = "审计日志常量，统一维护审计记录的兜底值和字段限制。")
public final class AuditConstant {

    /**
     * 失败原因最大长度
     */
    public static final int MAX_ERROR_MESSAGE_LENGTH = 500;

    private AuditConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
