package com.dwl.model.domain.code_analysis.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 变更分析仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层
 *
 * @Author ByDWL
 */
@Schema(description = """
        变更分析仓储接口
        
        定义在领域层，实现在基础设施层
        """)
public interface ChangeAnalysisRepository extends Repository<ChangeAnalysis, Long> {

    /**
     * 根据分析编号查找
     *
     * @param analysisNo 分析编号
     * @return 变更分析，未找到则为空
     */
    Optional<ChangeAnalysis> findByAnalysisNo(String analysisNo);

    /**
     * 根据 ID 加载聚合根及其影响范围
     *
     * @param id 分析 ID
     * @return 变更分析，未找到则为 null
     */
    ChangeAnalysis findByIdWithScopes(Long id);

    /**
     * 删除分析的单个影响范围
     * <p>
     * 仅人工新增条目会走到这里，自动条目不允许删除
     *
     * @param analysisId 分析 ID
     * @param scopeId    影响范围 ID
     * @return 删除行数
     */
    int deleteAffectedScope(Long analysisId, Long scopeId);

    /**
     * 统计指定前缀的分析编号数量
     * <p>
     * 用于生成 CA-yyyyMMdd-NNNN 形式的当日流水号
     *
     * @param prefix 分析编号前缀，如 CA-20261112-
     * @return 匹配的记录数
     */
    long countByAnalysisNoPrefix(String prefix);

    /**
     * 查询提交记录已关联的分析 ID
     * <p>
     * 供 Webhook 幂等判定使用，关联关系属于聚合内部结构，不向应用层暴露
     *
     * @param commitId 提交记录 ID
     * @return 分析 ID，未关联则为空
     */
    Optional<Long> findAnalysisIdByCommitId(Long commitId);

    /**
     * 统计分析下的影响范围数量
     * <p>
     * 影响范围属于聚合内部结构，人工调整风险等级重算分数时由仓储提供数量，避免应用层直接访问 Mapper
     *
     * @param analysisId 分析 ID
     * @return 影响范围数量
     */
    long countAffectedScopes(Long analysisId);

    /**
     * 查询分析关联的变更文件路径
     * <p>
     * 异步生成变更摘要时作为 AI 入参，数据来自分析阶段落库的 changed_file 影响范围
     *
     * @param analysisId 分析 ID
     * @return 变更文件路径列表
     */
    List<String> findChangedFilePaths(Long analysisId);

    /**
     * 查询分析落库的补丁文本
     * <p>
     * 补丁在创建分析时一次性落库，异步摘要只读取该列，不随聚合整体加载
     *
     * @param analysisId 分析 ID
     * @return 补丁文本，旧分析或未采集时为 null
     */
    String findDiffPatch(Long analysisId);

    /**
     * 抢占 AI 摘要生成资格
     * <p>
     * 仅当状态为待生成，或生成中已超过回收时限时才更新成功；返回 0 表示已有消费者在处理，
     * 调用方应直接跳过，避免重复调用 AI 服务
     *
     * @param analysisId  分析 ID
     * @param staleBefore 生成中超时阈值，早于该时间的生成中记录允许被回收
     * @return 更新行数
     */
    int claimAiSummaryGeneration(Long analysisId, LocalDateTime staleBefore);

    /**
     * 待生成状态下写入 AI 变更摘要
     * <p>
     * 条件更新保证重复投递与并发消费下只有一次写入成功，返回 0 表示已被其他消费者补齐
     *
     * @param analysisId     分析 ID
     * @param summary        AI 变更摘要
     * @param testSuggestion AI 测试建议
     * @param source         摘要来源（llm 或 heuristic）
     * @return 更新行数
     */
    int completeAiSummaryIfPending(Long analysisId, String summary, String testSuggestion, String source);

    /**
     * 待生成状态下标记 AI 摘要不可用
     *
     * @param analysisId 分析 ID
     * @param reason     不可用原因
     * @return 更新行数
     */
    int markAiSummaryUnavailableIfPending(Long analysisId, String reason);

}
