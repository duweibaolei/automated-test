package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.assembler.TestCaseVoAssembler;
import com.dwl.service.test_management.application.command.testcase.UpdateTestCaseCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新测试用例命令处理器
 * <p>
 * 流程：加载聚合根 -> 部分更新基本信息 -> 可选状态变更 -> 保存 ->
 * 按需按差异同步覆盖范围 (scopes 为 null 时不改动)
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        更新测试用例命令处理器
        
        流程：加载聚合根 -> 部分更新基本信息 -> 可选状态变更 -> 保存 ->按需按差异同步覆盖范围 (scopes 为 null 时不改动)
        """)
public class UpdateTestCaseCommandHandler {

    private final TestCaseRepository testCaseRepository;

    /**
     * 处理更新测试用例命令
     *
     * @param command 更新测试用例命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateTestCaseCommand command) {
        // 1. 加载聚合根
        TestCase testCase = testCaseRepository.findById(command.getCaseId());
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }

        // 2. 聚合根内完成部分更新与状态校验
        testCase.updateBasicInfo(command.getCaseName(), command.getModuleName(),
                resolveSource(command.getSource(), testCase.getSource()),
                command.getPriority(), command.getDescription(), command.getPreCondition(),
                command.getEnvId(), SecurityUtil.getCurrentUserId());
        testCase.changeStatus(command.getStatus());

        // 3. 仓储保存
        testCaseRepository.save(testCase);

        // 4. 覆盖范围按差异同步 (仅在显式传入时)
        if (Objects.nonNull(command.getScopes())) {
            testCaseRepository.syncScopeRelations(testCase.getId(),
                    TestCaseVoAssembler.toScopeRelations(testCase.getId(), command.getScopes()));
        }
        log.info("测试用例已更新：id={}，status={}", testCase.getId(), testCase.getStatus());
    }

    /**
     * 解析更新后的来源
     * <p>
     * 命令显式传入来源时以命令为准；未传入且原用例为自动生成时，手动编辑意味着人工已介入，
     * 来源流转为 hybrid
     *
     * @param requested 命令来源，可为空
     * @param current   当前来源
     * @return 更新后的来源
     */
    private String resolveSource(String requested, String current) {
        if (Objects.nonNull(requested) && !requested.isBlank()) {
            return requested;
        }
        if (SourceType.AUTO.getCode().equals(current)) {
            return SourceType.HYBRID.getCode();
        }
        return requested;
    }
}
