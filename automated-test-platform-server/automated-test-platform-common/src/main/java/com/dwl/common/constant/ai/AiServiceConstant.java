package com.dwl.common.constant.ai;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * AI 服务调用常量
 * <p>
 * 统一维护 AI 服务接口路径和响应业务码，外部请求和响应契约保持不变。
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 服务调用常量
        
        统一维护 AI 服务接口路径和响应业务码，外部请求和响应契约保持不变。
        """)
public final class AiServiceConstant {

    /**
     * 服务间鉴权请求头
     * <p>
     * 与 Python AI 服务的 {@code SERVICE_AUTH_TOKEN} 配套，Java 侧按同一令牌发送，
     * 由 AI 服务统一校验
     */
    public static final String SERVICE_TOKEN_HEADER = "X-ATP-Token";

    /**
     * 健康检查路径
     */
    public static final String HEALTH_PATH = "/api/health";
    /**
     * 风险评估路径
     */
    public static final String RISK_PATH = "/api/risk-assessment";
    /**
     * 变更摘要路径
     */
    public static final String SUMMARY_PATH = "/api/summary";
    /**
     * 根因分析路径
     */
    public static final String ROOT_CAUSE_PATH = "/api/root-cause";
    /**
     * 用例生成路径
     */
    public static final String CASE_GENERATION_PATH = "/api/case-generation";
    /**
     * Agent 同步编排路径
     */
    public static final String AGENT_RUN_PATH = "/api/agent/run";
    /**
     * Agent 异步编排路径
     */
    public static final String AGENT_RUNS_PATH = "/api/agent/runs";
    /**
     * 知识文档入库准备路径
     */
    public static final String KNOWLEDGE_PREPARE_PATH = "/api/knowledge/prepare";
    /**
     * 知识语义检索路径
     */
    public static final String KNOWLEDGE_SEARCH_PATH = "/api/knowledge/search";
    /**
     * 记忆文本向量化路径
     */
    public static final String MEMORY_EMBED_PATH = "/api/memory/embed";
    /**
     * 记忆语义召回路径
     */
    public static final String MEMORY_SEARCH_PATH = "/api/memory/search";
    /**
     * AI 服务成功业务码
     */
    public static final int SUCCESS_CODE = 200;
    /**
     * AI 服务运行记录不存在业务码
     */
    public static final int NOT_FOUND_CODE = 404;
    /**
     * AI 服务调用失败错误提示前缀
     */
    public static final String CALL_FAILED_MESSAGE_PREFIX = "AI 服务调用失败，错误码 ";

    private AiServiceConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
