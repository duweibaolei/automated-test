package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.test_management.application.command.testcase.merge.MergeCaseStepCommand;
import com.dwl.service.test_management.application.command.testcase.merge.MergeGeneratedCaseCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 合并 AI 建议用例命令处理器
 * <p>
 * 流程：加载聚合根 -> 校验人工维护来源与版本 -> 更新基础信息 -> 保存 -> 整体替换步骤；
 * 人工维护来源含 manual/hybrid/imported，纯自动用例仍按重复跳过，不进入合并
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        合并 AI 建议用例命令处理器
        
        流程：加载聚合根 -> 校验人工维护来源与版本 -> 更新基础信息 -> 保存 -> 整体替换步骤；人工维护来源含 manual/hybrid/imported，纯自动用例仍按重复跳过，不进入合并
        """)
public class MergeGeneratedCaseCommandHandler {

    private final TestCaseRepository testCaseRepository;

    /**
     * 处理合并 AI 建议用例命令
     *
     * @param command 合并命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(MergeGeneratedCaseCommand command) {
        // 1. 加载聚合根
        TestCase testCase = testCaseRepository.findById(command.getCaseId());
        if (Objects.isNull(testCase)) {
            throw new BusinessException(ErrorCode.CASE_NOT_FOUND);
        }

        // 2. 只允许合并到人工参与维护的用例
        if (!isHumanMaintained(testCase.getSource())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "仅 manual/hybrid 用例支持合并 AI 建议");
        }

        // 3. 乐观锁前置校验，防止在过期快照上覆盖他人的修改
        if (Objects.nonNull(command.getExpectedVersion())
                && !command.getExpectedVersion().equals(testCase.getVersion())) {
            throw new BusinessException(ErrorCode.CASE_VERSION_CONFLICT);
        }

        // 4. 基础信息取命令值，来源固定流转为 hybrid
        testCase.updateBasicInfo(command.getCaseName(), null, SourceType.HYBRID.getCode(),
                command.getPriority(), command.getDescription(), command.getPreCondition(),
                null, SecurityUtil.getCurrentUserId());

        // 5. 先保存主表 (此时聚合内无步骤，不会插入), 再整体替换步骤
        testCaseRepository.save(testCase);
        if (Objects.nonNull(command.getSteps())) {
            testCase.replaceSteps(toSteps(command.getSteps()));
            testCaseRepository.replaceSteps(testCase.getId(), testCase.getSteps());
        }
        log.info("AI 建议已合并到用例：id={}，steps={}",
                testCase.getId(), testCase.getSteps().size());
    }

    /**
     * 判断来源是否由人工参与维护
     *
     * @param source 来源
     * @return 人工、混合或外部导入来源返回 true
     */
    private boolean isHumanMaintained(String source) {
        return SourceType.isHumanMaintained(source);
    }

    /**
     * 合并步骤入参转实体
     *
     * @param commands 步骤入参列表
     * @return 步骤实体列表
     */
    private List<CaseStep> toSteps(List<MergeCaseStepCommand> commands) {
        List<CaseStep> steps = new ArrayList<>(commands.size());
        for (MergeCaseStepCommand command : commands) {
            if (Objects.isNull(command)) {
                continue;
            }
            steps.add(BeanCopyUtils.copy(command, CaseStep.class));
        }
        return steps;
    }
}
