package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.event.AffectedScopeSelectionChangedEvent;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.code_analysis.application.command.AddManualScopeCommand;
import com.dwl.service.code_analysis.application.command.ScopeSelectionTargetCommand;
import com.dwl.service.code_analysis.application.command.UpdateScopeSelectionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 影响范围圈选命令处理器
 * <p>
 * 处理人工覆盖、新增、删除与恢复自动四类写操作。自动基线不覆盖，生效值按
 * 人工覆盖优先；每次写操作后发布圈选变更事件，由同步消费按当前范围重算用例关联，
 * 本处理器不创建自动任务。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        影响范围圈选命令处理器
        
        处理人工覆盖、新增、删除与恢复自动四类写操作。自动基线不覆盖，生效值按人工覆盖优先；每次写操作后发布圈选变更事件，由同步消费按当前范围重算用例关联，本处理器不创建自动任务。
        """)
public class AffectedScopeSelectionCommandHandler {

    private final ChangeAnalysisRepository changeAnalysisRepository;
    private final DomainEventPublisher eventPublisher;

    /**
     * 批量人工覆盖圈选结果
     *
     * @param command 批量调整命令
     * @return 本次调整条目数
     */
    public int updateSelection(UpdateScopeSelectionCommand command) {
        ChangeAnalysis changeAnalysis = load(command.getAnalysisId());
        Map<Long, Boolean> selections = new LinkedHashMap<>();
        for (UpdateScopeSelectionCommand.Item item : command.getItems()) {
            selections.put(item.getScopeId(), item.getSelected());
        }
        changeAnalysis.applyScopeSelection(selections, trimReason(command.getReason()),
                SecurityUtil.getCurrentUserId());
        changeAnalysisRepository.save(changeAnalysis);
        publish(changeAnalysis.getId());
        log.info("受影响范围选择已更新：analysisId={}，items={}",
                changeAnalysis.getId(), selections.size());
        return selections.size();
    }

    /**
     * 人工新增影响范围
     *
     * @param command 新增命令
     * @return 新增范围 ID
     */
    public Long addManual(AddManualScopeCommand command) {
        ChangeAnalysis changeAnalysis = load(command.getAnalysisId());
        AffectedScope scope = changeAnalysis.addManualScope(command.getScopeType(),
                command.getScopeName(), command.getScopePath(), trimReason(command.getReason()),
                SecurityUtil.getCurrentUserId());
        changeAnalysisRepository.save(changeAnalysis);
        publish(changeAnalysis.getId());
        log.info("手动受影响范围已添加：analysisId={}，scopeId={}",
                changeAnalysis.getId(), scope.getId());
        return scope.getId();
    }

    /**
     * 删除人工新增的影响范围
     *
     * @param command 删除命令
     */
    public void removeManual(ScopeSelectionTargetCommand command) {
        ChangeAnalysis changeAnalysis = load(command.getAnalysisId());
        changeAnalysis.removeManualScope(command.getScopeId());
        changeAnalysisRepository.deleteAffectedScope(command.getAnalysisId(), command.getScopeId());
        publish(changeAnalysis.getId());
        log.info("手动受影响范围已移除：analysisId={}，scopeId={}",
                changeAnalysis.getId(), command.getScopeId());
    }

    /**
     * 恢复自动圈选结论
     *
     * @param command 恢复命令
     */
    public void reset(ScopeSelectionTargetCommand command) {
        ChangeAnalysis changeAnalysis = load(command.getAnalysisId());
        changeAnalysis.resetScopeSelection(command.getScopeId());
        changeAnalysisRepository.save(changeAnalysis);
        publish(changeAnalysis.getId());
        log.info("受影响范围已重置为自动：analysisId={}，scopeId={}",
                changeAnalysis.getId(), command.getScopeId());
    }

    /**
     * 加载聚合根及其影响范围
     *
     * @param analysisId 分析 ID
     * @return 变更分析聚合根
     */
    private ChangeAnalysis load(Long analysisId) {
        ChangeAnalysis changeAnalysis = changeAnalysisRepository.findByIdWithScopes(analysisId);
        if (Objects.isNull(changeAnalysis)) {
            throw new BusinessException(ErrorCode.CHANGE_ANALYSIS_NOT_FOUND);
        }
        return changeAnalysis;
    }

    /**
     * 发布圈选变更事件
     *
     * @param analysisId 分析 ID
     */
    private void publish(Long analysisId) {
        eventPublisher.publish(new AffectedScopeSelectionChangedEvent(analysisId));
    }

    /**
     * 归一化原因文本
     *
     * @param reason 原始原因
     * @return 去除首尾空白后的原因，空白归一为 null
     */
    private String trimReason(String reason) {
        if (Objects.isNull(reason) || reason.isBlank()) {
            return null;
        }
        return reason.trim();
    }
}
