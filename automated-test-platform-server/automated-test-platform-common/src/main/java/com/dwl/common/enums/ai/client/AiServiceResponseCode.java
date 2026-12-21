package com.dwl.common.enums.ai.client;

import com.dwl.common.enums.base.ValuedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 服务响应业务码枚举
 * <p>
 * 统一维护 AI 服务调用返回的业务状态码及含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        AI 服务响应业务码枚举
        
        统一维护 AI 服务调用返回的业务状态码及含义。
        """)
public enum AiServiceResponseCode implements ValuedEnum {

    /**
     * 成功
     */
    SUCCESS(200, "成功"),
    /**
     * 运行记录不存在
     */
    NOT_FOUND(404, "运行记录不存在");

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
    public static AiServiceResponseCode of(int value) {
        return ValuedEnum.of(AiServiceResponseCode.class, value);
    }
}