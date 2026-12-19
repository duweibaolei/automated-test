package com.dwl.service.test_management.application.handler.testcase;

import com.dwl.common.enums.testmanagement.ScopeType;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.code_analysis.port.ChangeCaseGenerationPort;
import com.dwl.model.domain.code_analysis.port.ChangeCaseGenerationStatePort;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTarget;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTargetQueryPort;
import com.dwl.service.test_management.application.command.testcase.generate.GenerateTestCasesCommand;
import com.dwl.service.test_management.application.dto.CaseScopeDTO;
import com.dwl.service.test_management.application.vo.testcase.generation.TestCaseGenerationVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 变更分析自动生成用例处理器
 * <p>
 * 实现模型层 ChangeCaseGenerationPort: 按分析 ID 解析页面目标，复用
 * GenerateTestCasesCommandHandler 的生成与落库编排；单次分析最多 5 个页面，
 * 每个页面最多 5 条用例；单个页面失败只记录并继续，不影响事件确认
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        变更分析自动生成用例处理器
        
        实现模型层 ChangeCaseGenerationPort: 按分析 ID 解析页面目标，复用GenerateTestCasesCommandHandler 的生成与落库编排；单次分析最多 5 个页面，每个页面最多 5 条用例；单个页面失败只记录并继续，不影响事件确认
        """)
public class ChangeCaseGenerationHandler implements ChangeCaseGenerationPort {

    /**
     * 单次分析的页面目标上限
     *
     */
    private static final int MAX_TARGETS_PER_ANALYSIS = 5;

    /**
     * 单个页面的用例数量上限
     *
     */
    private static final int MAX_CASES_PER_TARGET = 5;

    private final ChangeCaseTargetQueryPort changeCaseTargetQueryPort;
    private final ChangeCaseGenerationStatePort changeCaseGenerationStatePort;
    private final GenerateTestCasesCommandHandler generateTestCasesCommandHandler;

    /**
     * 按分析结果自动生成用例并落库
     * <p>
     * 生成前先抢占分析级状态，只有把 pending 抢占为 generating 的消费者继续生成，
     * 重复投递或并发消费直接跳过；无页面目标标记 skipped，正常结束标记 generated，
     * 异常标记 failed 并吞掉，不影响事件确认
     *
     * @param analysisId 分析 ID
     * @return 本次实际创建的用例数量
     */
    @Override
    public int generateForAnalysis(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            log.warn("跳过自动生成用例：缺少 analysisId");
            return 0;
        }
        if (!changeCaseGenerationStatePort.claim(analysisId)) {
            log.info("跳过自动生成用例：生成任务已被领取，analysisId={}", analysisId);
            return 0;
        }
        try {
            return doGenerate(analysisId);
        } catch (RuntimeException exception) {
            // 意外失败标记 failed, 不让消费端因生成失败丢弃事件
            log.error("自动生成用例失败：analysisId={}", analysisId, exception);
            changeCaseGenerationStatePort.markFailed(analysisId);
            return 0;
        }
    }

    /**
     * 执行生成并回写终态
     *
     * @param analysisId 分析 ID
     * @return 本次实际创建的用例数量
     */
    private int doGenerate(Long analysisId) {
        List<ChangeCaseTarget> targets = changeCaseTargetQueryPort.resolveTargets(analysisId);
        if (Objects.isNull(targets) || targets.isEmpty()) {
            log.info("跳过自动生成用例：没有页面目标，analysisId={}", analysisId);
            changeCaseGenerationStatePort.markSkipped(analysisId);
            return 0;
        }

        int created = 0;
        int processed = 0;
        for (ChangeCaseTarget target : targets) {
            if (processed >= MAX_TARGETS_PER_ANALYSIS) {
                break;
            }
            processed++;
            try {
                TestCaseGenerationVO result =
                        generateTestCasesCommandHandler.generateAndPersist(toCommand(target));
                created += Objects.isNull(result.getTestCases()) ? 0 : result.getTestCases().size();
            } catch (Exception e) {
                // 单个页面失败只跳过，继续处理其余页面
                log.warn("按页面自动生成用例失败，继续执行：analysisId={}，page={}",
                        analysisId, target.pageUrl(), e);
            }
        }
        changeCaseGenerationStatePort.markGenerated(analysisId);
        log.info("自动生成用例完成：analysisId={}，targets={}，processed={}，created={}",
                analysisId, targets.size(), processed, created);
        return created;
    }

    /**
     * 构造生成命令
     *
     * @param target 页面目标
     * @return 生成命令
     */
    private GenerateTestCasesCommand toCommand(ChangeCaseTarget target) {
        CaseScopeDTO scope = new CaseScopeDTO();
        scope.setScopeType(ScopeType.FRONTEND_PAGE.getCode());
        scope.setScopePathPattern(target.pageUrl());

        return BeanCopyUtils.copy(target, GenerateTestCasesCommand.class, (source, command) -> {
            command.setScopes(List.of(scope));
            command.setMaxCases(MAX_CASES_PER_TARGET);
            command.setPreview(false);
        });
    }
}
