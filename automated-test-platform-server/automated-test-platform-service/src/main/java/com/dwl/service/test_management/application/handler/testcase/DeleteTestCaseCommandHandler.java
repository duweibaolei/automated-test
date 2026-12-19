package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.service.test_management.application.command.testcase.DeleteTestCaseCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除测试用例命令处理器
 * <p>
 * 逻辑删除：先校验用例存在，再交由仓储执行 MyBatis-Plus 逻辑删除
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除测试用例命令处理器
        
        逻辑删除：先校验用例存在，再交由仓储执行 MyBatis-Plus 逻辑删除
        """)
public class DeleteTestCaseCommandHandler {

    private final TestCaseRepository testCaseRepository;

    /**
     * 处理删除测试用例命令
     *
     * @param command 删除测试用例命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteTestCaseCommand command) {
        TestCase testCase = testCaseRepository.findById(command.getCaseId());
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }
        testCaseRepository.deleteById(testCase.getId());
        log.info("测试用例已逻辑删除：id={}，caseNo={}", testCase.getId(), testCase.getCaseNo());
    }
}
