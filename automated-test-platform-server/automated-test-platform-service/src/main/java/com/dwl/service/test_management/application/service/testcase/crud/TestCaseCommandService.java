package com.dwl.service.test_management.application.service.testcase.crud;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.test_management.application.command.testcase.CreateTestCaseCommand;
import com.dwl.service.test_management.application.command.testcase.DeleteTestCaseCommand;
import com.dwl.service.test_management.application.command.testcase.UpdateTestCaseCommand;
import com.dwl.service.test_management.application.handler.testcase.command.crud.CreateTestCaseCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.crud.DeleteTestCaseCommandHandler;
import com.dwl.service.test_management.application.handler.testcase.command.crud.UpdateTestCaseCommandHandler;
import com.dwl.common.transaction.NoCollisionRetry;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 测试用例基础写应用服务
 * <p>
 * 只编排创建、更新和删除命令，写操作走 CommandHandler，自身不含业务规则。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        测试用例基础写应用服务
        
        只编排创建、更新和删除命令，写操作走 CommandHandler，自身不含业务规则。
        """)
public class TestCaseCommandService implements ApplicationService {

    /** 协作依赖：{@link CreateTestCaseCommandHandler} */
    private final CreateTestCaseCommandHandler createTestCaseCommandHandler;
    /** 协作依赖：{@link UpdateTestCaseCommandHandler} */
    private final UpdateTestCaseCommandHandler updateTestCaseCommandHandler;
    /** 协作依赖：{@link DeleteTestCaseCommandHandler} */
    private final DeleteTestCaseCommandHandler deleteTestCaseCommandHandler;
    /** 协作依赖：{@link TestCaseNoCollisionRetry} */
    private final NoCollisionRetry testCaseNoCollisionRetry;

    /**
     * 创建测试用例
     *
     * @param command 创建测试用例命令
     * @return 新用例 ID
     */
    public Long create(CreateTestCaseCommand command) {
        log.info("创建测试用例：caseName={}，moduleName={}",
                command.getCaseName(), command.getModuleName());
        return testCaseNoCollisionRetry.execute(() -> createTestCaseCommandHandler.handle(command));
    }

    /**
     * 更新测试用例
     *
     * @param command 更新测试用例命令
     */
    public void update(UpdateTestCaseCommand command) {
        log.info("更新测试用例：caseId={}，status={}", command.getCaseId(), command.getStatus());
        updateTestCaseCommandHandler.handle(command);
    }

    /**
     * 删除测试用例（逻辑删除）
     *
     * @param command 删除测试用例命令
     */
    public void delete(DeleteTestCaseCommand command) {
        log.info("删除测试用例：caseId={}", command.getCaseId());
        deleteTestCaseCommandHandler.handle(command);
    }
}
