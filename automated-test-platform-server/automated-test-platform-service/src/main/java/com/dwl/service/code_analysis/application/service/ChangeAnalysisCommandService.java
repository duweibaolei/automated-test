package com.dwl.service.code_analysis.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.service.code_analysis.application.command.scope.AddManualScopeCommand;
import com.dwl.service.code_analysis.application.command.analysis.AdjustRiskLevelCommand;
import com.dwl.service.code_analysis.application.command.analysis.CreateChangeAnalysisCommand;
import com.dwl.service.code_analysis.application.command.analysis.CreateRegressionTaskCommand;
import com.dwl.service.code_analysis.application.command.scope.ScopeSelectionTargetCommand;
import com.dwl.service.code_analysis.application.command.scope.UpdateScopeSelectionCommand;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.AdjustRiskLevelCommandHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.AffectedScopeSelectionCommandHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.CreateChangeAnalysisCommandHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.command.CreateRegressionTaskCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.function.Supplier;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.ANALYSIS_NO_MAX_ATTEMPTS;

/**
 * 变更分析写操作应用服务
 * <p>
 * 代码分析域变更分析的写操作入口，负责编排创建分析、风险调整、回归任务生成与圈选维护对应的命令处理器，
 * 不包含业务规则；读操作由 {@link ChangeAnalysisQueryService} 承担，CQRS 隔离
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        变更分析写操作应用服务
        
        代码分析域变更分析的写操作入口，负责编排创建分析、风险调整、回归任务生成与圈选维护对应的命令处理器，
        不包含业务规则；读操作由 ChangeAnalysisQueryService 承担，CQRS 隔离
        """)
public class ChangeAnalysisCommandService implements ApplicationService {

    /** 协作依赖：{@link CreateChangeAnalysisCommandHandler} */
    private final CreateChangeAnalysisCommandHandler createChangeAnalysisCommandHandler;
    /** 协作依赖：{@link AdjustRiskLevelCommandHandler} */
    private final AdjustRiskLevelCommandHandler adjustRiskLevelCommandHandler;
    /** 协作依赖：{@link CreateRegressionTaskCommandHandler} */
    private final CreateRegressionTaskCommandHandler createRegressionTaskCommandHandler;
    /** 协作依赖：{@link AffectedScopeSelectionCommandHandler} */
    private final AffectedScopeSelectionCommandHandler affectedScopeSelectionCommandHandler;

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
