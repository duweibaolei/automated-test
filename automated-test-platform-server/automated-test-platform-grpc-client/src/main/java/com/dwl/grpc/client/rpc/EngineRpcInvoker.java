package com.dwl.grpc.client.rpc;

import com.dwl.common.enums.code_analysis.engine.EngineResponseCode;
import com.dwl.grpc.client.exception.EngineCallFailedException;
import com.dwl.grpc.client.exception.EngineNotImplementedException;
import com.dwl.grpc.client.exception.EngineUnavailableException;
import com.dwl.grpc.client.exception.EngineUnprocessableException;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.function.Function;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 引擎 RPC 调用模板
 * <p>
 * 统一传输异常转换和业务响应码校验，各 RPC 只维护自己的请求与响应映射。
 * <p>
 * 业务码分支：200 成功；501 转换为 {@link EngineNotImplementedException}；
 * 422 转换为 {@link EngineUnprocessableException}（修订无法解析，区别于 400 参数错误）；
 * 其他非 200 统一转换为 {@link EngineCallFailedException}。
 *
 * @Author ByDWL
 */
@Slf4j
public final class EngineRpcInvoker {

    private EngineRpcInvoker() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 执行带业务码的 RPC 并校验响应
     *
     * @param rpcName          RPC 名称
     * @param traceId          链路追踪标识，可为空；有值时随日志输出便于与引擎日志关联
     * @param call             实际调用
     * @param codeExtractor    响应业务码读取函数
     * @param messageExtractor 响应消息读取函数
     * @param <T>              响应类型
     * @return 业务码为 200 的原始响应
     */
    public static <T> T invoke(String rpcName, String traceId, RpcCall<T> call,
                               Function<T, Integer> codeExtractor,
                               Function<T, String> messageExtractor) {
        T response = invokeTransport(rpcName, traceId, call);
        int code = codeExtractor.apply(response);
        if (code == EngineResponseCode.OK.getValue()) {
            return response;
        }
        String message = messageExtractor.apply(response);
        if (code == EngineResponseCode.UNIMPLEMENTED.getValue()) {
            log.warn("引擎能力未实现：rpc={}，traceId={}，code={}，message={}",
                    rpcName, nullToEmpty(traceId), code, message);
            throw new EngineNotImplementedException(rpcName, code, message);
        }
        if (code == EngineResponseCode.UNPROCESSABLE.getValue()) {
            log.warn("引擎无法处理请求实体（修订无法解析为目标对象）：rpc={}，traceId={}，"
                            + "code={}，message={}",
                    rpcName, nullToEmpty(traceId), code, message);
            throw new EngineUnprocessableException(rpcName, code, message);
        }
        log.warn("引擎调用业务失败：rpc={}，traceId={}，code={}，message={}",
                rpcName, nullToEmpty(traceId), code, message);
        throw new EngineCallFailedException(rpcName, code, message);
    }

    /**
     * 执行 RPC 并统一转换传输异常
     *
     * @param rpcName RPC 名称
     * @param traceId 链路追踪标识，可为空
     * @param call    实际调用
     * @param <T>     响应类型
     * @return 原始响应
     */
    public static <T> T invokeTransport(String rpcName, String traceId, RpcCall<T> call) {
        try {
            return call.invoke();
        } catch (StatusRuntimeException exception) {
            log.warn("引擎 gRPC 调用失败：rpc={}，traceId={}，status={}",
                    rpcName, nullToEmpty(traceId), exception.getStatus(), exception);
            throw new EngineUnavailableException(
                    "引擎 gRPC 调用失败：rpc=" + rpcName + "，status=" + exception.getStatus(),
                    exception);
        }
    }

    /**
     * 空值转为空串，避免日志出现 null
     *
     * @param value 原值
     * @return 非空字符串
     */
    private static String nullToEmpty(String value) {
        return Objects.isNull(value) ? "" : value;
    }

    /**
     * 单次 RPC 调用函数
     *
     * @param <T> 响应类型
     */
    @FunctionalInterface
    public interface RpcCall<T> {

        /**
         * 执行调用
         *
         * @return RPC 响应
         */
        T invoke();
    }
}