package com.dwl.common.exception;

import com.dwl.common.enums.ErrorCode;

import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 业务断言工具
 * <p>
 * 统一封装实体查询结果判空与业务异常抛出，减少各应用处理器中重复的空值判断与错误码抛出样板代码。
 *
 * @Author ByDWL
 */
public final class BusinessAssert {

    /**
     * 私有构造函数，防止实例化
     */
    private BusinessAssert() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 校验对象非空，为空时抛出指定业务错误码
     *
     * @param value     待校验对象
     * @param errorCode 为空时抛出的业务错误码
     * @param <T>       对象类型
     * @return 原对象
     */
    public static <T> T requireFound(T value, ErrorCode errorCode) {
        if (Objects.isNull(value)) {
            throw new BusinessException(errorCode);
        }
        return value;
    }
}