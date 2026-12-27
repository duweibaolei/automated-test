package com.dwl.dao.execution.infrastructure.failure;

import com.dwl.dao.execution.mapper.execution.ExecutionResultFailureMapper;
import com.dwl.model.domain.execution.entity.ExecutionResultFailure;
import com.dwl.model.domain.execution.port.failure.ExecutionResultFailurePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 执行结果受理失败记录仓储实现
 * <p>
 * 每次写入单独开启事务，与结果受理事务隔离：受理回滚不会带走失败记录，
 * 记录写入失败也不会回滚受理结果
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ExecutionResultFailureRepositoryImpl implements ExecutionResultFailurePort {

    /** 协作依赖：{@link ExecutionResultFailureMapper} */
    private final ExecutionResultFailureMapper executionResultFailureMapper;

    /**
     * 记录一条结果受理失败
     *
     * @param executionId  执行记录 ID，可为空
     * @param eventId      消息事件 ID
     * @param errorClass   失败异常的类名
     * @param errorSummary 失败摘要
     * @param attempt      已投递次数
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void record(Long executionId, String eventId, String errorClass, String errorSummary, int attempt) {
        executionResultFailureMapper.insert(ExecutionResultFailure.create(
                executionId, eventId, errorClass, errorSummary, attempt));
    }
}