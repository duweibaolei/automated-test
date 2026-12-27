package com.dwl.service.execution.application.service.task;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.model.domain.execution.port.execution.ArtifactContent;
import com.dwl.model.domain.execution.port.execution.ExecutionArtifactStorage;
import com.dwl.model.domain.execution.port.execution.StoredArtifact;
import com.dwl.service.execution.application.command.lifecycle.TriggerTestTaskCommand;
import com.dwl.service.execution.application.handler.execution.query.ExecutionLogQueryHandler;
import com.dwl.service.execution.application.handler.execution.query.ExecutionStepListQueryHandler;
import com.dwl.service.execution.application.handler.execution.query.TaskExecutionListQueryHandler;
import com.dwl.service.execution.application.handler.execution.command.TriggerTestTaskCommandHandler;
import com.dwl.service.execution.application.query.debug.ExecutionStepListQuery;
import com.dwl.service.execution.application.query.task.TaskExecutionListQuery;
import com.dwl.service.execution.application.vo.artifact.ArtifactUrlVO;
import com.dwl.service.execution.application.vo.execution.ExecutionLogsVO;
import com.dwl.service.execution.application.vo.execution.ExecutionStepVO;
import com.dwl.service.execution.application.vo.execution.TaskExecutionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 任务执行应用服务
 * <p>
 * 执行触发的写入口与执行记录、步骤结果的读入口；Controller 唯一依赖的对象
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        任务执行应用服务
        
        执行触发的写入口与执行记录、步骤结果的读入口；Controller 唯一依赖的对象
        """)
public class TaskExecutionApplicationService implements ApplicationService {

    /** 协作依赖：{@link TriggerTestTaskCommandHandler} */
    private final TriggerTestTaskCommandHandler triggerTestTaskCommandHandler;
    /** 协作依赖：{@link TaskExecutionListQueryHandler} */
    private final TaskExecutionListQueryHandler taskExecutionListQueryHandler;
    /** 协作依赖：{@link ExecutionStepListQueryHandler} */
    private final ExecutionStepListQueryHandler executionStepListQueryHandler;
    /** 协作依赖：{@link ExecutionLogQueryHandler} */
    private final ExecutionLogQueryHandler executionLogQueryHandler;
    /** 协作依赖：{@link ExecutionArtifactStorage} */
    private final ExecutionArtifactStorage executionArtifactStorage;

    /**
     * 触发测试任务
     *
     * @param command 触发测试任务命令
     */
    public void trigger(TriggerTestTaskCommand command) {
        log.info("触发测试任务：taskId={}", command.getTaskId());
        triggerTestTaskCommandHandler.handle(command);
    }

    /**
     * 查询任务的执行记录
     *
     * @param query 任务执行记录列表查询
     * @return 执行记录列表
     */
    public List<TaskExecutionVO> listByTask(TaskExecutionListQuery query) {
        log.info("查询任务执行记录：taskId={}", query.getTaskId());
        return taskExecutionListQueryHandler.handle(query);
    }

    /**
     * 查询执行记录的步骤结果
     *
     * @param query 执行步骤结果列表查询
     * @return 步骤结果列表
     */
    public List<ExecutionStepVO> listSteps(ExecutionStepListQuery query) {
        log.info("查询执行步骤：executionId={}", query.getExecutionId());
        return executionStepListQueryHandler.handle(query);
    }

    /**
     * 查询执行过程日志
     *
     * @param executionId 执行记录 ID
     * @param afterSeq    起始序号（不含）
     * @param limit       最大返回条数
     * @return 日志列表与终态标记
     */
    public ExecutionLogsVO listLogs(Long executionId, Long afterSeq, Integer limit) {
        log.info("查询执行日志：executionId={}，afterSeq={}", executionId, afterSeq);
        return executionLogQueryHandler.handle(executionId, afterSeq, limit);
    }

    /**
     * 存储执行产物
     *
     * @param executionId 执行记录 ID
     * @param kind        产物类型
     * @param fileName    原始文件名
     * @param content     文件内容
     * @return 产物地址
     */
    public ArtifactUrlVO storeArtifact(Long executionId, String kind, String fileName, byte[] content) {
        StoredArtifact stored = executionArtifactStorage.store(executionId, kind, fileName, content);
        log.info("存储执行产物：executionId={}，kind={}，storageKey={}",
                executionId, kind, stored.storageKey());
        return new ArtifactUrlVO(stored.url());
    }

    /**
     * 读取执行产物
     *
     * @param storageKey 存储键
     * @return 产物内容
     */
    public ArtifactContent loadArtifact(String storageKey) {
        return executionArtifactStorage.load(storageKey);
    }
}
