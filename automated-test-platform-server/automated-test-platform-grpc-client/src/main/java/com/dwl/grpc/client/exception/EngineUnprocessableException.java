package com.dwl.grpc.client.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;

/**
 * 引擎无法处理请求实体异常
 * <p>
 * 引擎返回 422 时抛出，表示仓库修订无法解析为目标对象（提交无法 peel 成树对象），
 * 与 400 参数错误语义不同；继承 {@link EngineCallFailedException}，
 * 既有按业务失败处理的调用方与全局异常处理器无需改动即可继续生效。
 *
 * @Author ByDWL
 */
@Schema(description = """
        引擎无法处理请求实体异常
        
        引擎返回 422 时抛出，表示仓库修订无法解析为目标对象（提交无法 peel 成树对象），
        与 400 参数错误语义不同；继承 {@link EngineCallFailedException}，
        既有按业务失败处理的调用方与全局异常处理器无需改动即可继续生效。
        """)
public class EngineUnprocessableException extends EngineCallFailedException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 构造引擎无法处理请求实体异常。
     *
     * @param rpcName RPC 名称
     * @param code    引擎业务码
     * @param message 引擎返回的消息
     */
    public EngineUnprocessableException(String rpcName, int code, String message) {
        super(rpcName, code, message);
    }
}