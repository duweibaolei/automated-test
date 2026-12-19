package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.model.domain.execution.port.task.AutoTaskCreationPort;
import com.dwl.service.code_analysis.application.command.CreateRegressionTaskCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 生成变更分析回归任务命令处理器
 * <p>
 * 校验分析存在 -> 解析用例范围（显式传入优先，否则取已圈选用例） -> 经执行域端口创建待执行任务。
 * 跨域只依赖 model 层端口，不直接引用执行域仓储或 Mapper
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        生成变更分析回归任务命令处理器
        
        校验分析存在 -> 解析用例范围（显式传入优先，否则取已圈选用例） -> 经执行域端口创建待执行任务。跨域只依赖 model 层端口，不直接引用执行域仓储或 Mapper
        """)
public class CreateRegressionTaskCommandHandler {

    private final ChangeAnalysisRepository changeAnalysisRepository;
    private final AffectedCaseSelectionPort affectedCaseSelectionPort;
    private final AutoTaskCreationPort autoTaskCreationPort;

    /**
     * 处理生成回归任务命令
     *
     * @param command 生成回归任务命令
     * @return 新任务 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateRegressionTaskCommand command) {
        Long analysisId = command.getAnalysisId();
        if (Objects.isNull(analysisId) || !changeAnalysisRepository.existsById(analysisId)) {
            throw new BusinessException(ErrorCode.CHANGE_ANALYSIS_NOT_FOUND);
        }

        // 显式传入的用例优先，为空时回落到该分析已圈选的用例
        List<Long> caseIds = distinct(command.getCaseIds());
        if (caseIds.isEmpty()) {
            caseIds = distinct(affectedCaseSelectionPort.findSelectedCaseIds(analysisId));
        }
        if (caseIds.isEmpty()) {
            throw new BusinessException(ErrorCode.NO_AFFECTED_CASES);
        }

        Long taskId = autoTaskCreationPort.createRegressionTask(
                analysisId, command.getTaskName(), caseIds);
        log.info("已发起回归任务请求：analysisId={}，taskId={}，cases={}",
                analysisId, taskId, caseIds.size());
        return taskId;
    }

    /**
     * 去重并过滤空用例 ID
     *
     * @param caseIds 原始用例 ID
     * @return 去重后的用例 ID
     */
    private List<Long> distinct(List<Long> caseIds) {
        if (Objects.isNull(caseIds) || caseIds.isEmpty()) {
            return List.of();
        }
        Set<Long> unique = new LinkedHashSet<>();
        caseIds.stream().filter(Objects::nonNull).forEach(unique::add);
        return List.copyOf(unique);
    }
}
