package com.dwl.ai.client;

import com.dwl.ai.client.dto.AiHealthResult;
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
import com.dwl.common.exception.ai.client.AiServiceException;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * AI 服务客户端
 * <p>
 * 定义与 Python AI 服务 5 个 HTTP 接口一一对应的方法，上层只依赖此接口，不感知 HTTP 细节
 * 所有方法失败时抛出 {@link AiServiceException} 的具体子类，
 * 调用方可按异常类型区分「不可用」「超时」「返回体异常」「已禁用」并决定是否降级
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 服务客户端
        
        定义与 Python AI 服务 5 个 HTTP 接口一一对应的方法，上层只依赖此接口，不感知 HTTP 细节。
        所有方法失败时抛出 AiServiceException 的具体子类，
        调用方可按异常类型区分「不可用」「超时」「返回体异常」「已禁用」并决定是否降级。
        """)
public interface AiServiceClient {

    /**
     * 健康检查
     *
     * @return 健康状态
     */
    AiHealthResult health();

    /**
     * 风险评估
     *
     * @param request 风险评估请求
     * @return 风险评估结果
     */
    RiskAssessmentResult assessRisk(RiskAssessmentRequest request);

    /**
     * 变更摘要
     *
     * @param request 变更摘要请求
     * @return 变更摘要结果
     */
    ChangeSummaryResult summarize(SummaryRequest request);

    /**
     * 根因分析
     *
     * @param request 根因分析请求
     * @return 根因分析结果
     */
    RootCauseResult analyzeRootCause(RootCauseRequest request);

    /**
     * 用例生成
     *
     * @param request 用例生成请求
     * @return 用例生成结果
     */
    CaseGenerationResult generateTestCases(CaseGenerationRequest request);

    /**
     * 同步 Agent 编排
     *
     * @param request 编排请求
     * @return 运行结果
     */
    AgentRunResult runAgent(AgentRunRequest request);

    /**
     * 异步 Agent 编排
     * <p>
     * 相同 runId 由 AI 侧保证幂等，不会二次编排
     *
     * @param request 编排请求
     * @return 受理结果
     */
    AgentRunAccepted submitAgentRun(AgentRunRequest request);

    /**
     * 轮询 Agent 运行结果
     *
     * @param runId 编排运行 ID
     * @return 运行结果，AI 侧不存在该运行返回 null
     */
    AgentRunResult getAgentRun(String runId);

    /**
     * 知识文档入库准备
     * <p>
     * 只做切分与向量化，不写库；写库由 Java 在本地事务内完成
     *
     * @param request 入库准备请求
     * @return 入库准备结果
     */
    KnowledgePrepareResult prepareKnowledge(KnowledgePrepareRequest request);

    /**
     * 知识语义检索
     * <p>
     * 候选由 Java 读出后随请求下发，AI 只做查询向量化与精确余弦打分
     *
     * @param request 检索请求
     * @return 检索结果
     */
    KnowledgeSearchResult searchKnowledge(KnowledgeSearchRequest request);

    /**
     * 记忆文本向量化
     * <p>
     * 只做向量化与编码，记忆落库与去重由 Java 负责
     *
     * @param request 向量化请求
     * @return 向量化结果
     */
    MemoryEmbedResult embedMemories(MemoryEmbedRequest request);

    /**
     * 记忆语义召回
     * <p>
     * 候选由 Java 读出后随请求下发，AI 只做查询向量化与精确余弦打分
     *
     * @param request 召回请求
     * @return 召回结果
     */
    MemorySearchResult searchMemories(MemorySearchRequest request);
}
