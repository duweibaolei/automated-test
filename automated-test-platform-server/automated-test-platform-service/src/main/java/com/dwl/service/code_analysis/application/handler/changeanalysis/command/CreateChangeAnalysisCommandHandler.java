package com.dwl.service.code_analysis.application.handler.changeanalysis.command;

import com.dwl.common.ddd.DomainEventPublisher;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.ai.client.AiResultSource;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.exception.code_analysis.CodeAnalysisException;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.model.domain.code_analysis.repository.ChangeAnalysisRepository;
import com.dwl.model.domain.code_analysis.valueobject.ChangeScale;
import com.dwl.model.domain.code_analysis.valueobject.DiffPatch;
import com.dwl.model.domain.code_analysis.valueobject.RiskAssessment;
import com.dwl.service.code_analysis.application.command.analysis.CreateChangeAnalysisCommand;
import com.dwl.service.code_analysis.application.exception.EngineAnalysisFailedException;
import com.dwl.service.code_analysis.application.port.AiRiskAssessmentPort;
import com.dwl.service.code_analysis.application.port.EngineAnalysisPort;
import com.dwl.service.code_analysis.application.port.dto.AiRiskAssessmentRequest;
import com.dwl.service.code_analysis.application.port.dto.AiRiskAssessmentResult;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisRequest;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;
import com.dwl.service.code_analysis.application.support.AnalysisJsonAssembler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.ANALYSIS_FAILURE_REASON_MAX_LENGTH;
import static com.dwl.common.constant.common.BizNoConstant.*;
import static com.dwl.common.util.text.TextUtils.truncate;

/**
 * 创建变更分析命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成变更分析用例
 * 流程：触发来源校验 -> 仓库存在性校验 -> 提交幂等重入判定 -> 生成分析编号 -> 聚合根创建并开始
 * -> 调用引擎分析端口 -> (引擎业务失败则落 failed 与原因并返回) -> 调用 AI 风险评估
 * -> 聚合根完成并写入影响范围 -> 仓储保存 -> 发布变更分析完成事件
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateChangeAnalysisCommandHandler {

    /** 协作依赖：{@link GitRepositoryInfoPort} */
    private final GitRepositoryInfoPort gitRepositoryInfoPort;
    /** 协作依赖：{@link ChangeAnalysisRepository} */
    private final ChangeAnalysisRepository changeAnalysisRepository;
    /** 协作依赖：{@link EngineAnalysisPort} */
    private final EngineAnalysisPort engineAnalysisPort;
    /** 协作依赖：{@link AiRiskAssessmentPort} */
    private final AiRiskAssessmentPort aiRiskAssessmentPort;
    /** 协作依赖：{@link DomainEventPublisher} */
    private final DomainEventPublisher eventPublisher;

    /**
     * 取第一个非空值
     * <p>
     * 引擎未取到 diff 统计且命令也未带规模时返回 {@code null}，由聚合根按 0 落库，
     * 不能用 {@link Objects#requireNonNullElse}，它在两个入参都为空时会抛 NPE。
     *
     * @param primary  优先取值
     * @param fallback 兜底取值
     * @return 第一个非空值，可能为 {@code null}
     */
    private static Integer firstNonNull(Integer primary, Integer fallback) {
        return Objects.nonNull(primary) ? primary : fallback;
    }

    /**
     * 处理创建变更分析命令
     *
     * @param command 创建变更分析命令
     * @return 新分析 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateChangeAnalysisCommand command) {
        validateCreateCommand(command);
        Optional<Long> existingAnalysisId = findExistingAnalysisId(command);
        if (existingAnalysisId.isPresent()) {
            return existingAnalysisId.get();
        }
        ChangeAnalysis changeAnalysis = ChangeAnalysis.create(
                generateAnalysisNo(), command.getRepoId(), command.getBranch(), command.getStartCommitHash(),
                command.getEndCommitHash(), command.getTriggerSource(), command.getTriggerUserId());
        changeAnalysis.startAnalysis();
        EngineAnalysisResult result = analyzeWithEngine(command, changeAnalysis);
        if (Objects.isNull(result)) {
            return changeAnalysis.getId();
        }
        Optional<AiRiskAssessmentResult> aiAssessment = assessByAiQuietly(command, result);
        String riskLevel = aiAssessment.map(AiRiskAssessmentResult::getRiskLevel).orElse(result.getRiskLevel());
        String riskSource = aiAssessment.map(AiRiskAssessmentResult::getSource)
                .orElse(AiResultSource.HEURISTIC.getCode());
        log.info("变更分析风险来源已确定：repoId={}，riskLevel={}，source={}",
                command.getRepoId(), riskLevel, riskSource);
        completeAnalysis(changeAnalysis, result, command, aiAssessment, riskLevel, riskSource);
        changeAnalysisRepository.save(changeAnalysis);
        log.info("变更分析已创建：id={}，analysisNo={}，riskLevel={}，riskScore={}",
                changeAnalysis.getId(), changeAnalysis.getAnalysisNo(),
                changeAnalysis.getRiskLevel(), changeAnalysis.getRiskScore());
        /* 8. 在完成状态事务内发布领域事件
         * RabbitDomainEventPublisher 内部已吞掉 MQ 异常只记日志，发布失败不会回滚业务事务 */
        eventPublisher.publish(new ChangeAnalysisCompletedEvent(changeAnalysis));
        return changeAnalysis.getId();
    }

    /**
     * 校验触发来源与仓库存在性
     *
     * @param command 创建变更分析命令
     */
    private void validateCreateCommand(CreateChangeAnalysisCommand command) {
        if (!SourceType.exists(command.getTriggerSource())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "触发来源不合法");
        }
        if (gitRepositoryInfoPort.findRepoInfo(command.getRepoId()).isEmpty()) {
            throw CodeAnalysisException.repositoryNotFound(command.getRepoId());
        }
    }

    /**
     * 查询同一提交已存在的分析，用于幂等重入保护
     *
     * @param command 创建变更分析命令
     * @return 已存在的分析 ID
     */
    private Optional<Long> findExistingAnalysisId(CreateChangeAnalysisCommand command) {
        if (Objects.isNull(command.getCommitId())) {
            return Optional.empty();
        }
        Optional<Long> existing = changeAnalysisRepository.findAnalysisIdByCommitId(command.getCommitId());
        existing.ifPresent(analysisId -> log.info("该提交已存在变更分析，跳过：repoId={}，commitId={}，analysisId={}",
                command.getRepoId(), command.getCommitId(), analysisId));
        return existing;
    }

    /**
     * 调用引擎分析；引擎业务失败时落 failed 与原因并返回 null
     *
     * @param command        创建变更分析命令
     * @param changeAnalysis 变更分析聚合根
     * @return 引擎分析结果，失败返回 null
     */
    private EngineAnalysisResult analyzeWithEngine(CreateChangeAnalysisCommand command,
                                                   ChangeAnalysis changeAnalysis) {
        try {
            return engineAnalysisPort.analyze(toRequest(command));
        } catch (EngineAnalysisFailedException exception) {
            changeAnalysis.failAnalysis(truncate(exception.getMessage(), ANALYSIS_FAILURE_REASON_MAX_LENGTH));
            changeAnalysisRepository.save(changeAnalysis);
            log.error("变更分析失败：id={}，analysisNo={}，repoId={}，reason={}",
                    changeAnalysis.getId(), changeAnalysis.getAnalysisNo(), command.getRepoId(),
                    exception.getMessage());
            return null;
        }
    }

    /**
     * 回填引擎结果、风险评分与手动补充信息
     *
     * @param changeAnalysis 变更分析聚合根
     * @param result         引擎分析结果
     * @param command        创建变更分析命令
     * @param aiAssessment   AI 风险评估结果
     * @param riskLevel      最终风险等级
     * @param riskSource     风险来源
     */
    private void completeAnalysis(ChangeAnalysis changeAnalysis, EngineAnalysisResult result,
                                  CreateChangeAnalysisCommand command,
                                  Optional<AiRiskAssessmentResult> aiAssessment,
                                  String riskLevel, String riskSource) {
        changeAnalysis.completeAnalysis(riskLevel, result.getSummary(), result.getTestSuggestion());
        for (EngineAnalysisResult.AffectedScopeDraft scope : result.getAffectedScopes()) {
            changeAnalysis.addAffectedScope(scope.getScopeType(), scope.getScopeName(),
                    scope.getScopePath(), scope.getImpactKind(), scope.getEvidence(),
                    scope.getChangeType(), AnalysisJsonAssembler.toPathsJson(scope.getRelatedFiles()));
        }
        // 4.1.1 记录引擎返回的变更文件列表，供影响关系图构建文件节点；
        // 旧分析没有该字段时，图数据侧回退到 changed_file 影响范围
        changeAnalysis.recordChangedFileList(AnalysisJsonAssembler.toPathsJson(result.getChangedFilePaths()));
        // 4.2 记录变更规模：优先用引擎实际 diff 统计，引擎未取到 diff 时回退命令入参；
        // 都取不到时落 0 并在 VO 标记规模未知，这里不能抛异常
        changeAnalysis.recordChangeScale(ChangeScale.of(
                firstNonNull(result.getChangedFiles(), command.getChangedFiles()),
                firstNonNull(result.getAdditions(), command.getAdditions()),
                firstNonNull(result.getDeletions(), command.getDeletions())));
        // 4.3 记录引擎补丁文本：落库前脱敏，空白补丁按 NULL 落库，摘要侧据此走空 diff 降级
        changeAnalysis.recordDiffPatch(DiffPatch.of(result.getDiffPatch(), result.isDiffPatchTruncated()));
        // 4.4 记录手动补充说明：空白按 NULL 落库
        changeAnalysis.recordManualDescription(command.getManualDescription());
        // 5. 关联已保存的提交记录（Webhook 场景）
        if (Objects.nonNull(command.getCommitId())) {
            changeAnalysis.associateCommit(command.getCommitId());
        }
        // 6. 写入时计算一次风险分数与风险因素并随分析落库，查询侧不再重复计算；
        // 范围计数排除符号级条目，避免方法级追溯条目把风险分推到上限
        RiskAssessment assessment = RiskAssessment.assess(
                changeAnalysis, changeAnalysis.countRealAffectedScopes(), 0,
                aiAssessment.map(this::toAiFactors).orElse(List.of()), riskSource);
        changeAnalysis.applyRiskAssessment(assessment);
    }

    /**
     * 将 AI 风险因素映射为可落库的风险因素
     * <p>
     * AI 因素以「名称 + 取值」表达，不贡献分数，与本地计算的分数分项并列展示
     *
     * @param assessment AI 风险评估结果
     * @return 风险因素列表
     */
    private List<RiskAssessment.Factor> toAiFactors(AiRiskAssessmentResult assessment) {
        List<RiskAssessment.Factor> factors = new ArrayList<>();
        for (AiRiskAssessmentResult.RiskFactorItem item : assessment.getRiskFactors()) {
            factors.add(new RiskAssessment.Factor("AI_RISK_FACTOR", item.getName(), 0, item.getValue()));
        }
        return factors;
    }

    /**
     * 生成分析编号 CA-yyyyMMdd-NNNN
     *
     * @return 分析编号
     */
    private String generateAnalysisNo() {
        String prefix = ANALYSIS_NO_PREFIX + LocalDate.now().format(NO_DATE_FORMATTER) + NO_DATE_SEPARATOR;
        long sequence = changeAnalysisRepository.countByAnalysisNoPrefix(prefix) + 1;
        return prefix + String.format(SEQUENCE_FORMAT, sequence);
    }

    /**
     * 调用 AI 风险评估并吞掉业务上的失败
     * <p>
     * AI 只是可选增强：端口返回空或抛出任何运行时异常都不得阻断分析创建，
     * 此时保留引擎/启发式风险等级并记为 heuristic。
     *
     * @param command 创建变更分析命令
     * @param result  引擎分析结果
     * @return AI 风险评估结果，异常时为空
     */
    private Optional<AiRiskAssessmentResult> assessByAiQuietly(CreateChangeAnalysisCommand command,
                                                               EngineAnalysisResult result) {
        try {
            return aiRiskAssessmentPort.assess(AiRiskAssessmentRequest.builder()
                    .changedFiles(result.getChangedFilePaths())
                    .changeDescription(command.getCommitMessage())
                    .build());
        } catch (RuntimeException exception) {
            log.warn("AI 风险评估异常，保留引擎/启发式结果：repoId={}，reason={}",
                    command.getRepoId(), exception.getMessage(), exception);
            return Optional.empty();
        }
    }

    /**
     * 组装引擎分析请求
     *
     * @param command 创建变更分析命令
     * @return 引擎分析请求
     */
    private EngineAnalysisRequest toRequest(CreateChangeAnalysisCommand command) {
        List<String> messages = new ArrayList<>();
        if (Objects.nonNull(command.getCommitMessage()) && !command.getCommitMessage().isBlank()) {
            messages.add(command.getCommitMessage());
        }
        return BeanCopyUtils.copy(command, EngineAnalysisRequest.class,
                (source, target) -> target.setCommitMessages(messages));
    }
}