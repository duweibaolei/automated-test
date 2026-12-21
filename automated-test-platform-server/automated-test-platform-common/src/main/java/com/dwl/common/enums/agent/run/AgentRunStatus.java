package com.dwl.common.enums.agent.run;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Agent 编排运行状态枚举
 * <p>
 * 统一维护编排运行生命周期状态及终态判定。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "Agent 编排运行状态枚举")
public enum AgentRunStatus implements CodedEnum {

    /**
     * 运行中
     */
    RUNNING("running", "运行中", false),
    /**
     * 成功
     */
    SUCCESS("success", "成功", true),
    /**
     * 部分成功
     */
    PARTIAL("partial", "部分成功", true),
    /**
     * 失败
     */
    FAILED("failed", "失败", true);

    /**
     * 状态编码
     */
    @Schema(description = "状态编码")
    private final String code;

    /**
     * 状态描述
     */
    @Schema(description = "状态描述")
    private final String description;

    /**
     * 是否为终态
     */
    @Schema(description = "是否为终态")
    private final boolean terminal;

    /**
     * 根据编码获取枚举
     *
     * @param code 状态编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static AgentRunStatus fromCode(String code) {
        return CodedEnum.fromCode(AgentRunStatus.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 状态编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(AgentRunStatus.class, code);
    }
}