package com.dwl.common.enums.execution;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 任务状态枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "任务状态枚举")
public enum ExecutionTaskStatus implements CodedEnum {

    /**
     * 待执行
     */
    PENDING("pending", "待执行"),

    /**
     * 执行中
     */
    RUNNING("running", "执行中"),

    /**
     * 已暂停
     */
    PAUSED("paused", "已暂停"),

    /**
     * 已完成
     */
    COMPLETED("completed", "已完成"),

    /**
     * 执行失败
     */
    FAILED("failed", "执行失败"),

    /**
     * 已取消
     */
    CANCELLED("cancelled", "已取消"),

    /**
     * 通过
     */
    PASSED("passed", "通过"),

    /**
     * 跳过
     */
    SKIPPED("skipped", "跳过"),

    /**
     * 错误
     */
    ERROR("error", "错误");

    /**
     * 状态编码
     */
    private final String code;

    /**
     * 状态描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return ExecutionTaskStatus 枚举，若未找到则为 null
     */
    public static ExecutionTaskStatus fromCode(String code) {
        return CodedEnum.fromCode(ExecutionTaskStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ExecutionTaskStatus.class, code);
    }

}
