package com.dwl.model.domain.test_management.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.CaseStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.testmanagement.AutomationStatus;
import com.dwl.common.enums.testmanagement.CasePriority;
import com.dwl.common.enums.testmanagement.HandlingStatus;
import com.dwl.common.enums.testmanagement.ScopeType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.test_management.entity.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.*;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.STEP_ACTION_TYPE_REQUIRED_MESSAGE;

/**
 * 测试用例聚合根
 * <p>
 * 测试管理域的核心聚合根，封装测试用例的业务规则，
 * 包含用例基本信息、步骤列表、版本快照、标签关联、链路关联、分析关联和覆盖范围关联。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("test_case")
@Schema(description = """
        测试用例聚合根
        
        测试管理域的核心聚合根，封装测试用例的业务规则，
        包含用例基本信息、步骤列表、版本快照、标签关联、链路关联、分析关联和覆盖范围关联。
        """)
public class TestCase extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 更新接口允许设置的用例状态。
     * <p>
     * published 属于报告语义，不属于用例状态；暂不做流转矩阵，仅校验取值。
     */
    private static final Set<String> EDITABLE_STATUSES = Set.of(
            CaseStatus.ACTIVE.getCode(), CaseStatus.UNSTABLE.getCode(),
            CaseStatus.DISABLED.getCode(), CaseStatus.DRAFT.getCode());

    /**
     * 全部合法状态，供历史快照回滚校验（含 published）。
     */
    private static final Set<String> KNOWN_STATUSES = Set.of(
            CaseStatus.ACTIVE.getCode(), CaseStatus.UNSTABLE.getCode(),
            CaseStatus.DISABLED.getCode(), CaseStatus.PUBLISHED.getCode(),
            CaseStatus.DRAFT.getCode());

    /**
     * 覆盖范围路径模式最大长度。
     */
    private static final int SCOPE_PATH_PATTERN_MAX_LENGTH = 512;

    /**
     * 用例编号
     */
    @Schema(description = "用例编号",
            example = "TC-0001")
    private String caseNo;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称",
            example = "用户登录 - 正常流程")
    private String caseName;

    /**
     * 所属模块名称
     */
    @Schema(description = "所属模块名称",
            example = "用户管理")
    private String moduleName;

    /**
     * 用例来源
     */
    @Schema(description = "来源",
            example = "manual",
            implementation = SourceType.class)
    private String source;

    /**
     * 自动化状态：automated-已自动化，partial-部分自动化，manual-未自动化，unknown-未知，由 source 派生
     */
    @Schema(description = "自动化状态：automated-已自动化，partial-部分自动化，manual-未自动化，unknown-未知，由 source 派生",
            example = "manual",
            implementation = AutomationStatus.class)
    private String automationStatus;

    /**
     * AI 生成来源：llm-真实模型，heuristic-服务内启发式，为空表示非 AI 生成
     */
    @Schema(description = "AI 生成来源：llm-真实模型，heuristic-服务内启发式，为空表示非 AI 生成",
            example = "llm")
    private String generationSource;

    /**
     * 用例状态
     */
    @Schema(description = "状态",
            example = "active",
            implementation = CaseStatus.class)
    private String status;

    /**
     * 健康度评分（0-100）
     */
    @Schema(description = "健康度评分（0-100）",
            example = "100")
    private Integer healthScore;

    /**
     * 优先级
     */
    @Schema(description = "优先级",
            example = "P2")
    private String priority;

    /**
     * 版本号（乐观锁，由 MyBatis-Plus 维护）
     */
    @Schema(description = "版本号（乐观锁，由 MyBatis-Plus 维护）",
            example = "1")
    @Version
    private Integer version;

    /**
     * 用例描述
     */
    @Schema(description = "用例描述")
    private String description;

    /**
     * 前置条件
     */
    @Schema(description = "前置条件")
    private String preCondition;

    /**
     * 执行环境 ID
     */
    @Schema(description = "执行环境 ID")
    private Long envId;

    /**
     * 项目 ID，为空表示未归属项目
     */
    @Schema(description = "项目 ID，为空表示未归属项目")
    private Long projectId;

    /**
     * 需求版本 ID，为空表示未归属版本
     */
    @Schema(description = "需求版本 ID，为空表示未归属版本")
    private Long versionId;

    /**
     * 创建人 ID
     */
    @Schema(description = "创建人 ID")
    private Long createdBy;

    /**
     * 最后修改人 ID
     */
    @Schema(description = "最后修改人 ID")
    private Long lastModifiedBy;

    /**
     * 用例步骤列表
     */
    @Builder.Default
    private transient List<CaseStep> steps = new ArrayList<>();

    /**
     * 版本快照列表
     */
    @Builder.Default
    private transient List<CaseVersion> versions = new ArrayList<>();

    /**
     * 标签关联列表
     */
    @Builder.Default
    private transient List<CaseTagRelation> tagRelations = new ArrayList<>();

    /**
     * 链路关联列表
     */
    @Builder.Default
    private transient List<CaseLinkRelation> linkRelations = new ArrayList<>();

    /**
     * 分析关联列表
     */
    @Builder.Default
    private transient List<CaseAnalysisRelation> analysisRelations = new ArrayList<>();

    /**
     * 覆盖范围关联列表
     */
    @Builder.Default
    private transient List<CaseScopeRelation> scopeRelations = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建测试用例
     *
     * @param caseNo       用例编号
     * @param caseName     用例名称
     * @param moduleName   所属模块
     * @param source       来源
     * @param priority     优先级
     * @param description  用例描述
     * @param preCondition 前置条件
     * @param envId        执行环境 ID
     * @param createdBy    创建人 ID
     * @return 新测试用例
     */
    public static TestCase create(String caseNo, String caseName, String moduleName,
                                  String source, String priority, String description,
                                  String preCondition, Long envId, Long createdBy) {
        if (Objects.isNull(caseName) || caseName.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例名称不能为空");
        }
        if (Objects.nonNull(source) && !SourceType.exists(source)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例来源不合法：" + source);
        }
        if (Objects.nonNull(priority) && !CasePriority.exists(priority)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例优先级不合法：" + priority);
        }
        String normalizedSource = Objects.isNull(source) ? SourceType.MANUAL.getCode() : source;
        return TestCase.builder()
                .caseNo(caseNo).caseName(caseName).moduleName(moduleName)
                .source(normalizedSource)
                .automationStatus(AutomationStatus.fromSource(normalizedSource))
                .priority(Objects.isNull(priority) ? CasePriority.P2.getCode() : priority)
                .description(description)
                .preCondition(preCondition).envId(envId).createdBy(createdBy)
                .lastModifiedBy(createdBy).status(CaseStatus.DRAFT.getCode()).healthScore(100).version(1)
                .steps(new ArrayList<>()).versions(new ArrayList<>())
                .tagRelations(new ArrayList<>()).linkRelations(new ArrayList<>())
                .analysisRelations(new ArrayList<>()).scopeRelations(new ArrayList<>())
                .build();
    }

    /**
     * 添加步骤
     *
     * @param stepOrder   步骤顺序
     * @param elementId   元素 ID
     * @param actionType  动作类型
     * @param actionValue 动作值
     * @param assertType  断言类型
     * @param assertValue 断言值
     * @param waitTimeout 等待超时时间
     */
    public void addStep(Integer stepOrder, Long elementId, String actionType, String actionValue,
                        String assertType, String assertValue, Integer waitTimeout) {
        this.steps.add(CaseStep.create(this.id, stepOrder, elementId, actionType, actionValue,
                assertType, assertValue, waitTimeout));
    }

    /**
     * 整体替换用例步骤
     * <p>
     * 清空后按传入顺序重新追加，复用 CaseStep 工厂校验；步骤顺序统一从 1 连续编号，
     * 调用方无需保证入参顺序号合法。
     *
     * @param steps 新步骤列表，null 与空列表等价于清空
     */
    public void replaceSteps(List<CaseStep> steps) {
        List<CaseStep> validated = new ArrayList<>();
        int order = 1;
        if (Objects.nonNull(steps)) {
            for (CaseStep step : steps) {
                if (Objects.isNull(step)) {
                    continue;
                }
                if (Objects.isNull(step.getActionType()) || step.getActionType().isBlank()) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, STEP_ACTION_TYPE_REQUIRED_MESSAGE);
                }
                validated.add(CaseStep.create(this.id, order++, step.getElementId(), step.getActionType(),
                        step.getActionValue(), step.getAssertType(), step.getAssertValue(),
                        step.getWaitTimeout()));
            }
        }
        this.steps = new ArrayList<>(validated);
    }

    /**
     * 创建版本快照
     *
     * @param snapshotJson  快照 JSON
     * @param changeSummary 变更摘要
     * @param modifiedBy    修改人 ID
     */
    public void createVersion(String snapshotJson, String changeSummary, Long modifiedBy) {
        this.versions.add(CaseVersion.create(this.id, this.version, snapshotJson, changeSummary, modifiedBy));
    }

    /**
     * 发布用例
     */
    public void publish() {
        this.status = CaseStatus.ACTIVE.getCode();
    }

    /**
     * 禁用用例
     */
    public void disable() {
        this.status = CaseStatus.DISABLED.getCode();
    }

    /**
     * 标记为不稳定
     */
    public void markUnstable() {
        this.status = CaseStatus.UNSTABLE.getCode();
    }

    /**
     * 标记为受分析影响
     *
     * @param analysisId   分析 ID
     * @param affectedType 影响类型
     */
    public void markAffectedByAnalysis(Long analysisId, String affectedType) {
        this.analysisRelations.add(CaseAnalysisRelation.create(this.id, analysisId, affectedType, HandlingStatus.PENDING.getCode()));
    }

    /**
     * 获取步骤列表
     *
     * @return 不可变步骤列表
     */
    public List<CaseStep> getSteps() {
        return Collections.unmodifiableList(this.steps);
    }

    /**
     * 获取版本列表
     *
     * @return 不可变版本列表
     */
    public List<CaseVersion> getVersions() {
        return Collections.unmodifiableList(this.versions);
    }

    /**
     * 获取标签关联列表
     *
     * @return 不可变标签关联列表
     */
    public List<CaseTagRelation> getTagRelations() {
        return Collections.unmodifiableList(this.tagRelations);
    }

    /**
     * 获取链路关联列表
     *
     * @return 不可变链路关联列表
     */
    public List<CaseLinkRelation> getLinkRelations() {
        return Collections.unmodifiableList(this.linkRelations);
    }

    /**
     * 获取分析关联列表
     *
     * @return 不可变分析关联列表
     */
    public List<CaseAnalysisRelation> getAnalysisRelations() {
        return Collections.unmodifiableList(this.analysisRelations);
    }

    /* ================================================================
     * 用例维护方法
     * ================================================================ */

    /**
     * 部分更新用例基本信息
     * <p>
     * 入参为 null 表示不修改；版本号由 MyBatis-Plus 乐观锁插件在更新时自增，
     * 聚合根不再手工递增，否则会与插件使用的原始版本号错位。
     *
     * @param caseName     用例名称
     * @param moduleName   所属模块
     * @param source       来源
     * @param priority     优先级
     * @param description  用例描述
     * @param preCondition 前置条件
     * @param envId        执行环境 ID
     * @param modifiedBy   最后修改人 ID
     */
    public void updateBasicInfo(String caseName, String moduleName, String source, String priority,
                                String description, String preCondition, Long envId, Long modifiedBy) {
        if (Objects.nonNull(caseName)) {
            if (caseName.isBlank()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "用例名称不能为空");
            }
            this.caseName = caseName;
        }
        if (Objects.nonNull(moduleName)) {
            this.moduleName = moduleName;
        }
        if (Objects.nonNull(source)) {
            if (!SourceType.exists(source)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "用例来源不合法：" + source);
            }
            this.source = source;
            this.automationStatus = AutomationStatus.fromSource(source);
        }
        if (Objects.nonNull(priority)) {
            if (!CasePriority.exists(priority)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "用例优先级不合法：" + priority);
            }
            this.priority = priority;
        }
        if (Objects.nonNull(description)) {
            this.description = description;
        }
        if (Objects.nonNull(preCondition)) {
            this.preCondition = preCondition;
        }
        if (Objects.nonNull(envId)) {
            this.envId = envId;
        }
        this.lastModifiedBy = modifiedBy;
    }

    /**
     * 按历史快照恢复用例基础字段
     * <p>
     * 与部分更新的区别是空值同样生效，保证回滚后的字段与快照一致。
     *
     * @param caseName     用例名称
     * @param moduleName   所属模块
     * @param source       来源
     * @param status       状态
     * @param priority     优先级
     * @param description  用例描述
     * @param preCondition 前置条件
     * @param envId        执行环境 ID
     * @param modifiedBy   最后修改人 ID
     */
    public void restoreFromSnapshot(String caseName, String moduleName, String source, String status,
                                    String priority, String description, String preCondition,
                                    Long envId, Long modifiedBy) {
        if (Objects.isNull(caseName) || caseName.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例名称不能为空");
        }
        if (Objects.nonNull(source) && !SourceType.exists(source)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例来源不合法：" + source);
        }
        if (Objects.nonNull(priority) && !CasePriority.exists(priority)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例优先级不合法：" + priority);
        }
        if (Objects.nonNull(status) && !KNOWN_STATUSES.contains(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例状态不合法：" + status);
        }
        this.caseName = caseName;
        this.moduleName = moduleName;
        this.source = source;
        this.automationStatus = AutomationStatus.fromSource(source);
        this.status = Objects.isNull(status) ? this.status : status;
        this.priority = priority;
        this.description = description;
        this.preCondition = preCondition;
        this.envId = envId;
        this.lastModifiedBy = modifiedBy;
    }

    /**
     * 变更用例状态
     * <p>
     * 允许 active/unstable/disabled/draft，暂不校验前置状态。
     *
     * @param status 目标状态
     */
    public void changeStatus(String status) {
        if (Objects.isNull(status)) {
            return;
        }
        if (!EDITABLE_STATUSES.contains(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例状态不合法：" + status);
        }
        this.status = status;
    }

    /**
     * 整体替换覆盖范围
     * <p>
     * 传入 null 与空列表等价于清空；调用方需先判定「不修改」语义。
     *
     * @param relations 新的覆盖范围列表
     */
    public void replaceScopeRelations(List<CaseScopeRelation> relations) {
        List<CaseScopeRelation> validated = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        if (Objects.nonNull(relations)) {
            for (CaseScopeRelation relation : relations) {
                if (Objects.isNull(relation)) {
                    continue;
                }
                CaseScopeRelation newRelation =
                        newScopeRelation(relation.getScopeType(), relation.getScopePathPattern());
                if (!keys.add(newRelation.getScopeType() + "|" + newRelation.getScopePathPattern())) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST,
                            "覆盖范围重复：" + newRelation.getScopeType() + " " + newRelation.getScopePathPattern());
                }
                validated.add(newRelation);
            }
        }
        this.scopeRelations = new ArrayList<>(validated);
    }

    /**
     * 新增单条覆盖范围
     *
     * @param scopeType        范围类型
     * @param scopePathPattern 范围路径模式
     */
    public void addScopeRelation(String scopeType, String scopePathPattern) {
        CaseScopeRelation relation = newScopeRelation(scopeType, scopePathPattern);
        boolean duplicated = this.scopeRelations.stream()
                .anyMatch(item -> item.getScopeType().equals(relation.getScopeType())
                        && item.getScopePathPattern().equals(relation.getScopePathPattern()));
        if (duplicated) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "覆盖范围重复：" + relation.getScopeType() + " " + relation.getScopePathPattern());
        }
        this.scopeRelations.add(relation);
    }

    /**
     * 获取覆盖范围列表
     *
     * @return 不可变覆盖范围列表
     */
    public List<CaseScopeRelation> getScopeRelations() {
        return Collections.unmodifiableList(this.scopeRelations);
    }

    /**
     * 校验并构造覆盖范围实体
     *
     * @param scopeType        范围类型
     * @param scopePathPattern 范围路径模式
     * @return 新覆盖范围实体
     */
    private CaseScopeRelation newScopeRelation(String scopeType, String scopePathPattern) {
        if (!ScopeType.exists(scopeType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "覆盖范围类型不合法：" + scopeType);
        }
        if (Objects.isNull(scopePathPattern) || scopePathPattern.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "覆盖范围路径不能为空");
        }
        if (scopePathPattern.length() > SCOPE_PATH_PATTERN_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "覆盖范围路径长度不能超过"
                    + SCOPE_PATH_PATTERN_MAX_LENGTH);
        }
        return CaseScopeRelation.create(this.id, scopeType.trim(), scopePathPattern.trim());
    }

}
