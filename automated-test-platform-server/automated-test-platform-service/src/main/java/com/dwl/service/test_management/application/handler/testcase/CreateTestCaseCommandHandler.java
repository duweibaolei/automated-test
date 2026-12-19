package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.model.domain.test_management.service.CaseNoDomainService;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.command.testcase.CreateTestCaseCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 创建测试用例命令处理器
 * <p>
 * 流程：生成用例编号 -> 校验编号唯一 -> 聚合根工厂方法 -> 写入覆盖范围 -> 仓储保存
 * 业务规则位于聚合根内，Handler 只做编排，不直接操作 Mapper
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        创建测试用例命令处理器
        
        流程：生成用例编号 -> 校验编号唯一 -> 聚合根工厂方法 -> 写入覆盖范围 -> 仓储保存业务规则位于聚合根内，Handler 只做编排，不直接操作 Mapper
        """)
public class CreateTestCaseCommandHandler {

    private final TestCaseRepository testCaseRepository;

    /**
     * 处理创建测试用例命令
     *
     * @param command 创建测试用例命令
     * @return 新用例 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateTestCaseCommand command) {
        // 1. 生成编号并校验唯一
        String caseNo = CaseNoDomainService.nextCaseNo(testCaseRepository.findMaxCaseNoNumber());
        if (testCaseRepository.existsByCaseNo(caseNo)) {
            throw new BusinessException(ErrorCode.CASE_NO_EXISTS);
        }

        // 2. 工厂方法创建聚合根
        TestCase testCase = TestCase.create(caseNo, command.getCaseName(), command.getModuleName(),
                command.getSource(), command.getPriority(), command.getDescription(),
                command.getPreCondition(), command.getEnvId(), SecurityUtil.getCurrentUserId());

        // 3. 写入覆盖范围 (含范围类型与路径校验)
        testCase.replaceScopeRelations(
                TestCaseVoAssembler.toScopeRelations(testCase.getId(), command.getScopes()));

        // 4. 仓储保存
        testCaseRepository.save(testCase);
        log.info("测试用例已创建：id={}，caseNo={}", testCase.getId(), testCase.getCaseNo());
        return testCase.getId();
    }
}
