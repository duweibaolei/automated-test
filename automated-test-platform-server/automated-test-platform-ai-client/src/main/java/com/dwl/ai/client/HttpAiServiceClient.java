package com.dwl.ai.client;

import com.dwl.ai.client.config.AiServiceProperties;
import com.dwl.ai.client.dto.AiHealthResult;
import com.dwl.ai.client.dto.AiResponse;
import com.dwl.ai.client.dto.agent.AgentRunAccepted;
import com.dwl.ai.client.dto.agent.AgentRunRequest;
import com.dwl.ai.client.dto.agent.AgentRunResult;
import com.dwl.ai.client.dto.casegen.CaseGenerationRequest;
import com.dwl.ai.client.dto.casegen.CaseGenerationResult;
import com.dwl.ai.client.dto.knowledge.KnowledgePrepareRequest;
import com.dwl.ai.client.dto.knowledge.KnowledgePrepareResult;
import com.dwl.ai.client.dto.knowledge.KnowledgeSearchRequest;
import com.dwl.ai.client.dto.knowledge.KnowledgeSearchResult;
import com.dwl.ai.client.dto.memory.MemoryEmbedRequest;
import com.dwl.ai.client.dto.memory.MemoryEmbedResult;
import com.dwl.ai.client.dto.memory.MemorySearchRequest;
import com.dwl.ai.client.dto.memory.MemorySearchResult;
import com.dwl.ai.client.dto.risk.RiskAssessmentRequest;
import com.dwl.ai.client.dto.risk.RiskAssessmentResult;
import com.dwl.ai.client.dto.rootcause.RootCauseRequest;
import com.dwl.ai.client.dto.rootcause.RootCauseResult;
import com.dwl.ai.client.dto.summary.ChangeSummaryResult;
import com.dwl.ai.client.dto.summary.SummaryRequest;
import com.dwl.common.enums.ai.client.AiServiceResponseCode;
import com.dwl.common.exception.ai.client.AiServiceResponseException;
import com.dwl.common.util.json.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Objects;

import static com.dwl.common.constant.ai.AiServiceConstant.*;

/**
 * AI 服务 HTTP 客户端实现
 * <p>
 * 每个方法对应 AI 服务的一个 FastAPI 路由，请求/响应模型逐字段对齐其 Pydantic 定义，
 * 传输细节与重试策略全部交给 {@link AiServiceInvoker}，本类只负责接口映射
 *
 * @Author ByDWL
 */
@Slf4j
public class HttpAiServiceClient implements AiServiceClient {

    /**
     * 健康检查响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<AiHealthResult>> HEALTH_TYPE =
            new ParameterizedTypeReference<>() {
            };

    /**
     * 风险评估响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<RiskAssessmentResult>> RISK_TYPE =
            new ParameterizedTypeReference<>() {
            };

    /**
     * 变更摘要响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<ChangeSummaryResult>> SUMMARY_TYPE =
            new ParameterizedTypeReference<>() {
            };

    /**
     * 根因分析响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<RootCauseResult>> ROOT_CAUSE_TYPE =
            new ParameterizedTypeReference<>() {
            };

    /**
     * 用例生成响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<CaseGenerationResult>>
            CASE_GENERATION_TYPE = new ParameterizedTypeReference<>() {
    };

    /**
     * Agent 同步编排响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<AgentRunResult>> AGENT_RUN_TYPE =
            new ParameterizedTypeReference<>() {
            };

    /**
     * Agent 异步编排响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<AgentRunAccepted>> AGENT_RUN_ACCEPTED_TYPE =
            new ParameterizedTypeReference<>() {
            };

    /**
     * 知识文档入库准备响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<KnowledgePrepareResult>>
            KNOWLEDGE_PREPARE_TYPE = new ParameterizedTypeReference<>() {
    };

    /**
     * 知识语义检索响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<KnowledgeSearchResult>>
            KNOWLEDGE_SEARCH_TYPE = new ParameterizedTypeReference<>() {
    };

    /**
     * 记忆文本向量化响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<MemoryEmbedResult>>
            MEMORY_EMBED_TYPE = new ParameterizedTypeReference<>() {
    };

    /**
     * 记忆语义召回响应类型
     */
    private static final ParameterizedTypeReference<AiResponse<MemorySearchResult>>
            MEMORY_SEARCH_TYPE = new ParameterizedTypeReference<>() {
    };

    /**
     * 调用执行器
     */
    private final AiServiceInvoker invoker;

    /**
     * 使用配置构造客户端
     *
     * @param properties 客户端配置
     */
    public HttpAiServiceClient(AiServiceProperties properties) {
        this(properties, buildRestClient(properties), JsonUtils.nonNullMapper());
    }

    /**
     * 使用外部 RestClient 构造客户端，供测试注入
     *
     * @param properties   客户端配置
     * @param restClient   RestClient 实例
     * @param objectMapper JSON 序列化器
     */
    HttpAiServiceClient(AiServiceProperties properties, RestClient restClient,
                        ObjectMapper objectMapper) {
        this.invoker = new AiServiceInvoker(properties, restClient, objectMapper);
        log.info("AI 服务客户端已初始化：url={}，enabled={}，retryEnabled={}，maxAttempts={}",
                properties.getUrl(), properties.isEnabled(), properties.isRetryEnabled(),
                properties.getMaxAttempts());
    }

    /**
     * 构建 RestClient
     *
     * @param properties 客户端配置
     * @return RestClient 实例
     */
    private static RestClient buildRestClient(AiServiceProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.max(1, properties.getConnectTimeout())))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(Math.max(1, properties.getReadTimeout())));
        return RestClient.builder().requestFactory(requestFactory).build();
    }

    /** 健康检查 */
    @Override
    public AiHealthResult health() {
        return invoker.get("health", HEALTH_PATH, HEALTH_TYPE);
    }

    /** 风险评估 */
    @Override
    public RiskAssessmentResult assessRisk(RiskAssessmentRequest request) {
        return invoker.post("assessRisk", RISK_PATH, request, RISK_TYPE);
    }

    /** 变更摘要 */
    @Override
    public ChangeSummaryResult summarize(SummaryRequest request) {
        return invoker.post("summarize", SUMMARY_PATH, request, SUMMARY_TYPE);
    }

    /** 根因分析 */
    @Override
    public RootCauseResult analyzeRootCause(RootCauseRequest request) {
        return invoker.post("analyzeRootCause", ROOT_CAUSE_PATH, request, ROOT_CAUSE_TYPE);
    }

    /** 用例生成 */
    @Override
    public CaseGenerationResult generateTestCases(CaseGenerationRequest request) {
        return invoker.post("generateTestCases", CASE_GENERATION_PATH, request,
                CASE_GENERATION_TYPE);
    }

    /** 同步 Agent 编排 */
    @Override
    public AgentRunResult runAgent(AgentRunRequest request) {
        return invoker.post("runAgent", AGENT_RUN_PATH, request, AGENT_RUN_TYPE);
    }

    /** 异步 Agent 编排 */
    @Override
    public AgentRunAccepted submitAgentRun(AgentRunRequest request) {
        return invoker.post("submitAgentRun", AGENT_RUNS_PATH, request, AGENT_RUN_ACCEPTED_TYPE);
    }

    /** 轮询 Agent 运行结果 */
    @Override
    public AgentRunResult getAgentRun(String runId) {
        AiResponse<AgentRunResult> response = invoker.getEnvelope(
                "getAgentRun", AGENT_RUNS_PATH + "/" + runId, AGENT_RUN_TYPE);
        if (response.getCode() == AiServiceResponseCode.NOT_FOUND.getValue()) {
            log.info("未找到 AI Agent 运行记录：runId={}", runId);
            return null;
        }
        if (response.getCode() != AiServiceResponseCode.SUCCESS.getValue()) {
            throw new AiServiceResponseException("AI 服务业务码异常：operation=getAgentRun, runId="
                    + runId + ", code=" + response.getCode() + ", message=" + response.getMessage());
        }
        if (Objects.isNull(response.getData())) {
            throw new AiServiceResponseException("AI 服务返回数据为空：operation=getAgentRun, runId="
                    + runId);
        }
        return response.getData();
    }

    /** 知识文档入库准备 */
    @Override
    public KnowledgePrepareResult prepareKnowledge(KnowledgePrepareRequest request) {
        return invoker.post("prepareKnowledge", KNOWLEDGE_PREPARE_PATH, request,
                KNOWLEDGE_PREPARE_TYPE);
    }

    /** 知识语义检索 */
    @Override
    public KnowledgeSearchResult searchKnowledge(KnowledgeSearchRequest request) {
        return invoker.post("searchKnowledge", KNOWLEDGE_SEARCH_PATH, request,
                KNOWLEDGE_SEARCH_TYPE);
    }

    /** 记忆文本向量化 */
    @Override
    public MemoryEmbedResult embedMemories(MemoryEmbedRequest request) {
        return invoker.post("embedMemories", MEMORY_EMBED_PATH, request, MEMORY_EMBED_TYPE);
    }

    /** 记忆语义召回 */
    @Override
    public MemorySearchResult searchMemories(MemorySearchRequest request) {
        return invoker.post("searchMemories", MEMORY_SEARCH_PATH, request, MEMORY_SEARCH_TYPE);
    }
}