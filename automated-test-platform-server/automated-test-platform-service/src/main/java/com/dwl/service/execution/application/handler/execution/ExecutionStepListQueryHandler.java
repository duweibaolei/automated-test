package com.dwl.service.execution.application.handler.execution;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.execution.mapper.execution.ExecutionStepResultMapper;
import com.dwl.dao.execution.mapper.execution.TaskExecutionMapper;
import com.dwl.model.domain.execution.entity.ExecutionStepResult;
import com.dwl.service.execution.application.assembler.ExecutionVoAssembler;
import com.dwl.service.execution.application.query.ExecutionStepListQuery;
import com.dwl.service.execution.application.vo.execution.ExecutionStepVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 执行步骤结果列表查询处理器
 * <p>
 * CQRS 读操作，执行记录不存在时返回 3006
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        执行步骤结果列表查询处理器
        
        CQRS 读操作，执行记录不存在时返回 3006
        """)
public class ExecutionStepListQueryHandler {

    private final TaskExecutionMapper taskExecutionMapper;
    private final ExecutionStepResultMapper executionStepResultMapper;

    /**
     * 处理执行步骤结果列表查询
     *
     * @param query 执行步骤结果列表查询
     * @return 步骤结果列表
     */
    public List<ExecutionStepVO> handle(ExecutionStepListQuery query) {
        if (Objects.isNull(taskExecutionMapper.selectById(query.getExecutionId()))) {
            throw new BusinessException(ErrorCode.EXECUTION_NOT_FOUND);
        }
        List<ExecutionStepResult> steps = executionStepResultMapper.selectList(
                new LambdaQueryWrapper<ExecutionStepResult>()
                        .eq(ExecutionStepResult::getExecutionId, query.getExecutionId())
                        .orderByAsc(ExecutionStepResult::getStepOrder));
        return steps.stream().map(ExecutionVoAssembler::toVO).toList();
    }
}
