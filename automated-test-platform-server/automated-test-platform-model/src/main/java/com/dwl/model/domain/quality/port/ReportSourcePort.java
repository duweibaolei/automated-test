package com.dwl.model.domain.quality.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 报告数据源端口
 * <p>
 * 由质量报表域声明，由 dao 侧 ACL 实现；报告生成与查询需要读取执行记录、用例与任务展示信息，
 * 通过本端口跨域读取，不在质量域直接引用执行域或测试管理域的仓储与 Mapper
 *
 * @Author ByDWL
 */
@Schema(description = """
        报告数据源端口
        
        由质量报表域声明，由 dao 侧 ACL 实现；报告生成与查询需要读取执行记录、用例与任务展示信息，
        通过本端口跨域读取，不在质量域直接引用执行域或测试管理域的仓储与 Mapper
        """)
public interface ReportSourcePort {

    /**
     * 查询任务指定执行次数下的执行记录快照
     * <p>
     * 同一任务可重跑多次，每轮生成独立报告，因此报告数据源必须按执行次数过滤
     *
     * @param taskId    任务 ID
     * @param attemptNo 执行次数
     * @return 执行记录快照列表
     */
    List<TaskExecutionSnapshot> findTaskExecutions(Long taskId, Integer attemptNo);

    /**
     * 查询失败用例快照
     *
     * @param executionIds 执行记录 ID 集合
     * @return 失败用例快照列表
     */
    List<FailedCaseSnapshot> findFailedCases(Collection<Long> executionIds);

    /**
     * 查询任务名称
     *
     * @param taskIds 任务 ID 集合
     * @return 任务 ID 到名称的映射
     */
    Map<Long, String> findTaskNames(Collection<Long> taskIds);

    /**
     * 查询用例编号
     *
     * @param caseIds 用例 ID 集合
     * @return 用例 ID 到编号的映射
     */
    Map<Long, String> findCaseNos(Collection<Long> caseIds);

    /**
     * 查询执行记录的分析上下文
     *
     * @param executionId 执行记录 ID
     * @return 分析上下文，执行记录不存在返回 null
     */
    ExecutionAnalysisSnapshot findExecutionAnalysisContext(Long executionId);

    /**
     * 查询执行记录质量快照
     *
     * @param executionIds 执行记录 ID 集合
     * @return 执行质量快照列表
     */
    List<ExecutionQualitySnapshot> findExecutionQuality(Collection<Long> executionIds);

    /**
     * 查询任务关联的变更分析 ID
     *
     * @param taskId 任务 ID
     * @return 变更分析 ID，未关联返回 null
     */
    Long findTaskAnalysisId(Long taskId);

    /**
     * 查询覆盖链路的节点目标
     *
     * @param caseIds 用例 ID 集合
     * @return 节点目标快照列表
     */
    List<LinkNodeTargetSnapshot> findLinkNodeTargets(Collection<Long> caseIds);

    /**
     * 查询变更分析下全部任务的执行质量快照
     *
     * @param analysisId 变更分析 ID
     * @return 执行质量快照列表
     */
    List<ExecutionQualitySnapshot> findAnalysisExecutions(Long analysisId);

    /**
     * 查询执行记录关联的缺陷
     *
     * @param executionIds 执行记录 ID 集合
     * @return 缺陷简要快照列表
     */
    List<DefectBriefSnapshot> findDefectsByExecutionIds(Collection<Long> executionIds);

    /**
     * 查询变更分析简要信息
     *
     * @param analysisId 变更分析 ID
     * @return 分析简要快照，不存在返回 null
     */
    AnalysisBriefSnapshot findAnalysisBrief(Long analysisId);

    /**
     * 查询用例简要信息
     *
     * @param caseIds 用例 ID 集合
     * @return 用例简要快照列表
     */
    List<CaseBriefSnapshot> findCaseBriefs(Collection<Long> caseIds);

    /**
     * 按任务结束时间归日加载质量日统计快照，按环境与浏览器维度拆分
     *
     * @param statDate 统计日期
     * @return 各维度的质量日统计快照
     */
    List<DailyQualitySnapshot> loadDailyStatistics(LocalDate statDate);
}
