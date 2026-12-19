package com.dwl.common.result;


import com.dwl.common.enums.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

import static com.dwl.common.enums.ErrorCode.INTERNAL_ERROR;
import static com.dwl.common.enums.ErrorCode.SUCCESS;

/**
 * 统一响应体
 * <p>
 * 所有 API 接口的统一返回值的统一包装类，包含状态码、消息、数据和时间戳。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        统一响应体
        
        所有 API 接口的统一返回值的统一包装类，包含状态码、消息、数据和时间戳。
        """)
public class R<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 响应状态码
     */
    @Schema(description = "响应状态码",
            example = "200",
            implementation = ErrorCode.class)
    private int code;

    /**
     * 响应消息
     */
    @Schema(description = "响应消息",
            example = "操作成功")
    private String message;

    /**
     * 响应数据
     */
    @Schema(description = "响应数据")
    private T data;

    /**
     * 响应时间戳
     */
    @Schema(description = "响应时间戳")
    private long timestamp;

    /**
     * 默认构造函数
     */
    public R() {
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * 全参构造函数
     *
     * @param code    状态码
     * @param message 响应消息
     * @param data    响应数据
     */
    public R(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    /* ============================================================
     *  成功响应工厂方法
     * ============================================================ */

    /**
     * 返回成功响应（无数据）
     *
     * @param <T> 通用数据类型
     * @return 成功响应体
     */
    public static <T> R<T> ok() {
        return new R<>(SUCCESS.getCode(),
                SUCCESS.getMessage(),
                null);
    }

    /**
     * 返回带有数据的成功响应
     *
     * @param data 响应数据
     * @param <T>  通用数据类型
     * @return 成功响应体
     */
    public static <T> R<T> ok(T data) {
        return new R<>(SUCCESS.getCode(),
                SUCCESS.getMessage(),
                data);
    }

    /**
     * 返回成功响应（自定义消息和数据）
     *
     * @param data    响应数据
     * @param message 响应消息
     * @param <T>     通用数据类型
     * @return 成功响应体
     */
    public static <T> R<T> ok(T data, String message) {
        return new R<>(SUCCESS.getCode(),
                message, data);
    }

    /* ============================================================
     *  失败响应工厂方法
     * ============================================================ */

    /**
     * 返回失败响应
     *
     * @param <T> 通用数据类型
     * @return 失败响应体
     */
    public static <T> R<T> fail() {
        return new R<>(INTERNAL_ERROR.getCode(),
                INTERNAL_ERROR.getMessage(),
                null);
    }

    /**
     * 返回失败响应（使用 ErrorCode 枚举中的错误消息）
     *
     * @param errorCode 错误码枚举
     * @param <T>       通用数据类型
     * @return 失败响应体
     */
    public static <T> R<T> fail(ErrorCode errorCode) {
        return new R<>(errorCode.getCode(),
                errorCode.getMessage(),
                null);
    }

    /**
     * 返回失败响应（使用 ErrorCode 枚举和自定义消息）
     *
     * @param errorCode 错误码枚举
     * @param message   自定义消息
     * @param <T>       通用数据类型
     * @return 失败响应体
     */
    public static <T> R<T> fail(ErrorCode errorCode, String message) {
        return new R<>(errorCode.getCode(),
                message,
                null);
    }

}
