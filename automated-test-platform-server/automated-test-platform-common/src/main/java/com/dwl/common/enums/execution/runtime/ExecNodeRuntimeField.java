package com.dwl.common.enums.execution.runtime;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 执行节点运行态字段枚举
 * <p>
 * 统一维护节点运行态缓存中使用的字段名称与业务含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        执行节点运行态字段枚举
        
        统一维护节点运行态缓存中使用的字段名称与业务含义。
        """)
public enum ExecNodeRuntimeField implements CodedEnum {

    /**
     * 在飞任务数
     */
    IN_FLIGHT("inFlight", "在飞任务数"),
    /**
     * 最大并发
     */
    MAX_CONCURRENT("maxConcurrent", "最大并发"),
    /**
     * 浏览器类型
     */
    BROWSER_TYPE("browserType", "浏览器类型"),
    /**
     * 上报事件
     */
    EVENT("event", "上报事件"),
    /**
     * 节点上报时间
     */
    REPORTED_AT("reportedAt", "节点上报时间"),
    /**
     * 服务端受理时间
     */
    ACCEPTED_AT("acceptedAt", "服务端受理时间");

    /**
     * 字段名称
     */
    @Schema(description = "字段名称")
    private final String code;

    /**
     * 字段描述
     */
    @Schema(description = "字段描述")
    private final String description;

    /**
     * 根据字段名称获取枚举
     *
     * @param code 字段名称
     * @return 匹配的枚举，未找到则为 null
     */
    public static ExecNodeRuntimeField fromCode(String code) {
        return CodedEnum.fromCode(ExecNodeRuntimeField.class, code);
    }

    /**
     * 检查字段名称是否存在
     *
     * @param code 字段名称
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ExecNodeRuntimeField.class, code);
    }
}