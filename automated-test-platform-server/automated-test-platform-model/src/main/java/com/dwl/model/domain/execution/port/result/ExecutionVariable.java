package com.dwl.model.domain.execution.port.result;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行变量
 * <p>
 * 随执行指令下发给节点的环境变量；secret 仅用于节点日志脱敏，
 * 为满足「仅凭消息可执行」，敏感变量的 value 同样下发
 *
 * @param key    变量键
 * @param value  变量值
 * @param secret 是否敏感
 * @Author ByDWL
 */
@Schema(description = """
        执行变量
        
        随执行指令下发给节点的环境变量；secret 仅用于节点日志脱敏，
        为满足「仅凭消息可执行」，敏感变量的 value 同样下发
        """)
public record ExecutionVariable(
        @Schema(description = "变量键") String key,
        @Schema(description = "变量值") String value,
        @Schema(description = "是否敏感") Boolean secret
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
