package com.dwl.common.enums.code_analysis.engine;

import com.dwl.common.enums.base.ValuedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 引擎业务响应码枚举
 * <p>
 * 统一维护 C 引擎 gRPC 响应的业务状态码与含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        引擎业务响应码枚举
        
        统一维护 C 引擎 gRPC 响应的业务状态码与含义。
        """)
public enum EngineResponseCode implements ValuedEnum {

    /**
     * 成功
     */
    OK(200, "成功"),
    /**
     * 请求实体无法处理
     */
    UNPROCESSABLE(422, "请求实体无法处理"),
    /**
     * 能力未实现
     */
    UNIMPLEMENTED(501, "能力未实现");

    /**
     * 业务码
     */
    @Schema(description = "业务码")
    private final Integer value;

    /**
     * 业务码描述
     */
    @Schema(description = "业务码描述")
    private final String description;

    /**
     * 根据数值获取枚举
     *
     * @param value 业务码
     * @return 匹配的枚举，未找到则为 null
     */
    public static EngineResponseCode of(int value) {
        return ValuedEnum.of(EngineResponseCode.class, value);
    }
}