package com.dwl.common.exception;

import com.dwl.common.enums.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 业务异常
 * <p>
 * 业务逻辑中抛出的运行时异常，携带 ErrorCode 枚举以标识具体错误类型。
 *
 * @Author ByDWL
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = """
        业务异常
        
        业务逻辑中抛出的运行时异常，携带 ErrorCode 枚举以标识具体错误类型。
        """)
public class BusinessException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 错误码枚举
     */
    private final ErrorCode errorCode;

    /**
     * 使用 ErrorCode 枚举构造业务异常
     *
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /**
     * 使用 ErrorCode 枚举和自定义消息构造业务异常
     *
     * @param errorCode 错误码枚举
     * @param message   自定义错误信息
     */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * 使用 ErrorCode 枚举和原因异常构造业务异常
     *
     * @param errorCode 错误码枚举
     * @param cause     业务对应引发的异常
     */
    public BusinessException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
    }

    /**
     * 使用 ErrorCode 枚举、自定义消息和原因异常构造业务异常
     *
     * @param errorCode 错误码枚举
     * @param message   自定义错误信息
     * @param cause     业务对应引发的异常
     */
    public BusinessException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    /**
     * 获取错误码数值
     *
     * @return 错误码数值
     */
    public int getCode() {
        return errorCode.getCode();
    }

}
