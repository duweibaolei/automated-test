package com.dwl.ai.client.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI 服务统一响应体
 * <p>
 * 与 AI 服务 app/models/response.py 的 R<T> 对齐，字段为 code/message/data/timestamp
 *
 * @param <T> 业务数据类型
 * @Author ByDWL
 */
@Data
@Schema(description = """
        AI 服务统一响应体
        
        与 AI 服务 app/models/response.py 的 R<T> 对齐，字段为 code/message/data/timestamp
        """)
public class AiResponse<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务状态码，200 表示成功
     */
    @Schema(description = "业务状态码，200 表示成功")
    private int code;

    /**
     * 业务消息
     */
    @Schema(description = "业务消息")
    private String message;

    /**
     * 业务数据
     */
    @Schema(description = "业务数据")
    private T data;

    /**
     * 响应时间戳 (毫秒)
     */
    @Schema(description = "响应时间戳 (毫秒)")
    private long timestamp;
}
