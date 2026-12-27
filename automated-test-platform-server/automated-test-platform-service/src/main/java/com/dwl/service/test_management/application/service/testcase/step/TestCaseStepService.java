package com.dwl.service.test_management.application.service.testcase.step;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.testcase.step.CreateCaseStepCommand;
import com.dwl.service.test_management.application.command.testcase.step.DeleteCaseStepCommand;
import com.dwl.service.test_management.application.command.testcase.step.ReorderCaseStepsCommand;
import com.dwl.service.test_management.application.command.testcase.step.UpdateCaseStepCommand;
import com.dwl.service.test_management.application.handler.testcase.command.step.CreateCaseStepCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.step.DeleteCaseStepCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.step.ReorderCaseStepsCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.step.UpdateCaseStepCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.query.CaseStepListQueryHandler;
import com.dwl.service.test_management.application.query.CaseStepListQuery;
import com.dwl.service.test_management.application.vo.testcase.step.CaseStepVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 测试用例步骤应用服务
 * <p>
 * 编排步骤新增、更新、删除、排序与列表查询，写操作走 CommandHandler。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试用例步骤应用服务
        
        编排步骤新增、更新、删除、排序与列表查询，写操作走 CommandHandler。
        """)
public class TestCaseStepService implements ApplicationService {

    /** 协作依赖：{@link CreateCaseStepCommandHandler} */
    private final CreateCaseStepCommandHandler createCaseStepCommandHandler;
    /** 协作依赖：{@link UpdateCaseStepCommandHandler} */
    private final UpdateCaseStepCommandHandler updateCaseStepCommandHandler;
    /** 协作依赖：{@link DeleteCaseStepCommandHandler} */
    private final DeleteCaseStepCommandHandler deleteCaseStepCommandHandler;
    /** 协作依赖：{@link ReorderCaseStepsCommandHandler} */
    private final ReorderCaseStepsCommandHandler reorderCaseStepsCommandHandler;
    /** 协作依赖：{@link CaseStepListQueryHandler} */
    private final CaseStepListQueryHandler caseStepListQueryHandler;

    /**
     * 新增用例步骤
     *
     * @param command 新增用例步骤命令
     * @return 新步骤 ID
     */
    public Long createStep(CreateCaseStepCommand command) {
        log.info("创建用例步骤：caseId={}，actionType={}",
                command.getCaseId(), command.getActionType());
        return createCaseStepCommandHandler.handle(command);
    }

    /**
     * 更新用例步骤
     *
     * @param command 更新用例步骤命令
     */
    public void updateStep(UpdateCaseStepCommand command) {
        log.info("更新用例步骤：caseId={}，stepId={}", command.getCaseId(), command.getStepId());
        updateCaseStepCommandHandler.handle(command);
    }

    /**
     * 删除用例步骤
     *
     * @param command 删除用例步骤命令
     */
    public void deleteStep(DeleteCaseStepCommand command) {
        log.info("删除用例步骤：caseId={}，stepId={}", command.getCaseId(), command.getStepId());
        deleteCaseStepCommandHandler.handle(command);
    }

    /**
     * 调整用例步骤顺序
     *
     * @param command 用例步骤排序命令
     */
    public void reorderSteps(ReorderCaseStepsCommand command) {
        log.info("调整用例步骤顺序：caseId={}，stepIds={}", command.getCaseId(), command.getStepIds());
        reorderCaseStepsCommandHandler.handle(command);
    }

    /**
     * 查询用例步骤列表
     *
     * @param query 用例步骤列表查询
     * @return 步骤视图对象列表
     */
    public List<CaseStepVO> listSteps(CaseStepListQuery query) {
        log.info("查询用例步骤列表：caseId={}", query.getCaseId());
        return caseStepListQueryHandler.handle(query);
    }
}
