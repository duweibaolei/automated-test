package com.dwl.service.code_analysis.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.PageResult;
import com.dwl.service.code_analysis.application.command.*;
import com.dwl.service.code_analysis.application.handler.changeanalysis.*;
import com.dwl.service.code_analysis.application.handler.changeanalysis.impactgraph.ImpactGraphQueryHandler;
import com.dwl.service.code_analysis.application.query.*;
import com.dwl.service.code_analysis.application.query.impactgraph.ImpactGraphQuery;
import com.dwl.service.code_analysis.application.vo.*;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.QUERY_REPO_BRANCHES_LOG;

/**
 * 变更分析应用服务
 * <p>
 * 代码分析域变更分析的应用服务入口，Controller 唯一依赖的对象
 * 负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
 * 写操作走 CommandHandler，读操作走 QueryHandler，CQRS 隔离
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        变更分析应用服务
        
        代码分析域变更分析的应用服务入口，Controller 唯一依赖的对象
        负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
        写操作走 CommandHandler，读操作走 QueryHandler，CQRS 隔离
        """)
public class ChangeAnalysisApplicationService implements ApplicationService {

    /**
     * 分析编号冲突最大尝试次数（含首次）
     *
     */
    private static final int ANALYSIS_NO_MAX_ATTEMPTS = 3;

    /* ============================================================
     *  Command Handlers (写操作)
     * ============================================================ */
    private final CreateChangeAnalysisCommandHandler createChangeAnalysisCommandHandler;
    private final AdjustRiskLevelCommandHandler adjustRiskLevelCommandHandler;
    private final CreateRegressionTaskCommandHandler createRegressionTaskCommandHandler;
    private final AffectedScopeSelectionCommandHandler affectedScopeSelectionCommandHandler;

    /* ============================================================
     *  Query Handlers (读操作)
     * ============================================================ */
    private final ChangeAnalysisPageQueryHandler changeAnalysisPageQueryHandler;
    private final ChangeAnalysisDetailQueryHandler changeAnalysisDetailQueryHandler;
    private final ChangeAnalysisDiffQueryHandler changeAnalysisDiffQueryHandler;
    private final RiskAssessmentPageQueryHandler riskAssessmentPageQueryHandler;
    private final AffectedCasePageQueryHandler affectedCasePageQueryHandler;
    private final ChangeAnalysisStatisticsQueryHandler changeAnalysisStatisticsQueryHandler;
    private final RepositoryBranchQueryHandler repositoryBranchQueryHandler;
    private final ImpactGraphQueryHandler impactGraphQueryHandler;

    /**
     * 创建变更分析并执行引擎分析
     *
     * @param command 创建变更分析命令
     * @return 新分析 ID
     */
    public Long create(CreateChangeAnalysisCommand command) {
        log.info("创建变更分析：repoId={}，branch={}，triggerSource={}",
                command.getRepoId(), command.getBranch(), command.getTriggerSource());
        return retryOnAnalysisNoCollision(() -> createChangeAnalysisCommandHandler.handle(command));
    }

    /**
     * 分析编号唯一键冲突时重试
     * <p>
     * 编号仍为当日流水 +1，并发创建时可能撞 uk_analysis_no；每次重试都重新进入
     * Handler(独立事务)重新计数取号，最多尝试 3 次，耗尽后返回编号冲突错误码
     *
     * @param action 调用 CommandHandler 的动作
     * @param <T>    返回类型
     * @return 动作结果
     */
    private <T> T retryOnAnalysisNoCollision(Supplier<T> action) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (DuplicateKeyException exception) {
                if (attempt >= ANALYSIS_NO_MAX_ATTEMPTS) {
                    log.error("分析编号冲突，重试次数已耗尽：attempts={}", attempt, exception);
                    throw new BusinessException(ErrorCode.CHANGE_ANALYSIS_NO_CONFLICT);
                }
                log.warn("分析编号冲突，准备重试：attempt={}", attempt);
            }
        }
    }

    /**
     * 分页查询变更分析
     *
     * @param query 变更分析分页查询
     * @return 分页结果
     */
    public PageResult<ChangeAnalysisVO> page(ChangeAnalysisPageQuery query) {
        log.info("分页查询变更分析：repoId={}，status={}，pageNum={}，pageSize={}",
                query.getRepoId(), query.getStatus(), query.getPageNum(), query.getPageSize());
        return changeAnalysisPageQueryHandler.handle(query);
    }

    /**
     * 查询变更分析详情
     *
     * @param query 变更分析详情查询
     * @return 变更分析详情
     */
    public ChangeAnalysisDetailVO getDetail(ChangeAnalysisDetailQuery query) {
        log.info("查询变更分析详情：analysisId={}", query.getAnalysisId());
        return changeAnalysisDetailQueryHandler.handle(query);
    }

    /**
     * 查询变更分析差异
     *
     * @param analysisId 分析 ID
     * @return 脱敏补丁与截断标记
     */
    public ChangeAnalysisDiffVO getDiff(Long analysisId) {
        log.info("查询变更分析差异：analysisId={}", analysisId);
        return changeAnalysisDiffQueryHandler.handle(analysisId);
    }

    /**
     * 查询影响关系图
     *
     * @param query 影响关系图查询
     * @return 影响关系图
     */
    public ImpactGraphVO getImpactGraph(ImpactGraphQuery query) {
        log.info("查询影响关系图：analysisId={}", query.getAnalysisId());
        return impactGraphQueryHandler.handle(query);
    }

    /**
     * 调整风险等级
     *
     * @param command 调整风险等级命令
     */
    public void adjustRiskLevel(AdjustRiskLevelCommand command) {
        log.info("调整变更分析风险等级：analysisId={}，riskLevelManual={}",
                command.getAnalysisId(), command.getRiskLevelManual());
        adjustRiskLevelCommandHandler.handle(command);
    }

    /**
     * 按变更分析生成回归任务
     *
     * @param command 生成回归任务命令
     * @return 新任务 ID
     */
    public Long createRegressionTask(CreateRegressionTaskCommand command) {
        log.info("创建变更分析回归任务：analysisId={}，cases={}",
                command.getAnalysisId(),
                Objects.isNull(command.getCaseIds()) ? 0 : command.getCaseIds().size());
        return createRegressionTaskCommandHandler.handle(command);
    }

    /**
     * 分页查询风险评估
     *
     * @param query 风险评估分页查询
     * @return 分页结果
     */
    public PageResult<RiskAssessmentVO> pageRiskAssessment(RiskAssessmentPageQuery query) {
        log.info("分页查询风险评估：repoId={}，riskLevel={}，pageNum={}，pageSize={}",
                query.getRepoId(), query.getRiskLevel(), query.getPageNum(), query.getPageSize());
        return riskAssessmentPageQueryHandler.handle(query);
    }

    /**
     * 分页查询受影响用例
     *
     * @param query 受影响用例分页查询
     * @return 分页结果
     */
    public PageResult<AffectedCaseVO> pageAffectedCases(AffectedCasePageQuery query) {
        log.info("分页查询受影响用例：analysisId={}，affectedType={}，handlingStatus={}",
                query.getAnalysisId(), query.getAffectedType(), query.getHandlingStatus());
        return affectedCasePageQueryHandler.handle(query);
    }

    /**
     * 查询变更分析统计概览
     *
     * @param query 统计概览查询
     * @return 统计概览
     */
    public ChangeAnalysisStatisticsVO statistics(ChangeAnalysisStatisticsQuery query) {
        log.info("查询变更分析统计：repoId={}，branch={}，triggerSource={}",
                query.getRepoId(), query.getBranch(), query.getTriggerSource());
        return changeAnalysisStatisticsQueryHandler.handle(query);
    }

    /**
     * 查询仓库分支列表
     *
     * @param repoId 仓库 ID
     * @return 分支名列表
     */
    public List<String> listBranches(Long repoId) {
        log.info(QUERY_REPO_BRANCHES_LOG, repoId);
        return repositoryBranchQueryHandler.handle(repoId);
    }

    /**
     * 批量人工覆盖圈选结果
     *
     * @param command 批量调整命令
     * @return 本次调整条目数
     */
    public int updateScopeSelection(UpdateScopeSelectionCommand command) {
        log.info("更新受影响范围选择：analysisId={}，items={}",
                command.getAnalysisId(), command.getItems().size());
        return affectedScopeSelectionCommandHandler.updateSelection(command);
    }

    /**
     * 人工新增影响范围
     *
     * @param command 新增命令
     * @return 新增范围 ID
     */
    public Long addManualScope(AddManualScopeCommand command) {
        log.info("添加手动受影响范围：analysisId={}，scopeType={}，scopePath={}",
                command.getAnalysisId(), command.getScopeType(), command.getScopePath());
        return affectedScopeSelectionCommandHandler.addManual(command);
    }

    /**
     * 删除人工新增的影响范围
     *
     * @param command 删除命令
     */
    public void removeManualScope(ScopeSelectionTargetCommand command) {
        log.info("移除手动受影响范围：analysisId={}，scopeId={}",
                command.getAnalysisId(), command.getScopeId());
        affectedScopeSelectionCommandHandler.removeManual(command);
    }

    /**
     * 恢复自动圈选结论
     *
     * @param command 恢复命令
     */
    public void resetScopeSelection(ScopeSelectionTargetCommand command) {
        log.info("重置受影响范围选择：analysisId={}，scopeId={}",
                command.getAnalysisId(), command.getScopeId());
        affectedScopeSelectionCommandHandler.reset(command);
    }
}
