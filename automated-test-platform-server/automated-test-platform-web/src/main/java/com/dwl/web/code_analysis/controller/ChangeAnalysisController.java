package com.dwl.web.code_analysis.controller;

import com.dwl.common.audit.AuditActionParam;
import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.PageResult;
import com.dwl.common.result.R;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.service.code_analysis.application.command.*;
import com.dwl.service.code_analysis.application.query.*;
import com.dwl.service.code_analysis.application.service.ChangeAnalysisApplicationService;
import com.dwl.service.code_analysis.application.vo.*;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import com.dwl.web.code_analysis.dto.CreateChangeAnalysisRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_NUM_VALUE;
import static com.dwl.common.constant.common.PageConstant.DEFAULT_PAGE_SIZE_VALUE;

/**
 * 变更分析控制器
 * <p>
 * 代码分析域变更分析接口，Controller 只依赖 ChangeAnalysisApplicationService，
 * 不直接注入 Handler / Repository / Mapper
 * 读取接口要求 test:analysis:read，调整与生成任务要求 test:analysis:write
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "变更分析", description = """
        变更分析控制器
        
        代码分析域变更分析接口，Controller 只依赖 ChangeAnalysisApplicationService，
        不直接注入 Handler / Repository / Mapper
        读取接口要求 test:analysis:read，调整与生成任务要求 test:analysis:write
        """)
public class ChangeAnalysisController implements ApiActionProvider {

    private final ChangeAnalysisApplicationService changeAnalysisApplicationService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    /**
     * 创建变更分析
     *
     * @param request 创建变更分析请求
     * @return 新分析 ID，以字符串返回避免雪花 ID 在 JS 端丢精度
     */
    @ApiAction
    @Operation(summary = "创建变更分析", description = "创建变更分析并同步执行引擎分析")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "创建成功"),
            @ApiResponse(responseCode = "500", description = "仓库不存在或分析失败")
    })
    public R<String> create(@Valid @RequestBody CreateChangeAnalysisRequest request) {
        CreateChangeAnalysisCommand command = BeanCopyUtils.copy(request, CreateChangeAnalysisCommand.class);
        return R.ok(String.valueOf(changeAnalysisApplicationService.create(command)));
    }

    /**
     * 分页查询变更分析
     *
     * @param repoId        仓库 ID
     * @param branch        分支名
     * @param riskLevel     风险等级
     * @param status        状态
     * @param triggerSource 触发来源
     * @param pageNum       页码
     * @param pageSize      每页条数
     * @return 分页结果
     */
    @ApiAction
    @Operation(summary = "分页查询变更分析", description = "分页查询变更分析")
    public R<PageResult<ChangeAnalysisVO>> page(
            @RequestParam(required = false) Long repoId,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String triggerSource,
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize) {
        ChangeAnalysisPageQuery query = ChangeAnalysisPageQuery.builder()
                .repoId(repoId)
                .branch(branch)
                .riskLevel(riskLevel)
                .status(status)
                .triggerSource(triggerSource)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();
        return R.ok(changeAnalysisApplicationService.page(query));
    }

    /**
     * 查询变更分析统计概览
     *
     * @param repoId        仓库 ID
     * @param branch        分支名
     * @param triggerSource 触发来源
     * @return 统计概览
     */
    @ApiAction
    @Operation(summary = "查询变更分析统计概览", description = "按状态、生效风险等级与触发来源统计变更分析数量")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功")
    })
    public R<ChangeAnalysisStatisticsVO> statistics(
            @RequestParam(required = false) Long repoId,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String triggerSource) {
        ChangeAnalysisStatisticsQuery query = ChangeAnalysisStatisticsQuery.builder()
                .repoId(repoId)
                .branch(branch)
                .triggerSource(triggerSource)
                .build();
        return R.ok(changeAnalysisApplicationService.statistics(query));
    }

    /**
     * 查询仓库分支列表
     *
     * @param repoId 仓库 ID
     * @return 分支名列表
     */
    @ApiAction
    @Operation(summary = "查询仓库分支列表", description = "查询仓库默认分支与已入库提交涉及的分支，默认分支置首")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "仓库不存在")
    })
    public R<List<String>> listBranches(
            @RequestParam Long repoId) {
        return R.ok(changeAnalysisApplicationService.listBranches(repoId));
    }

    /**
     * 查询变更分析详情
     *
     * @param id 分析 ID
     * @return 变更分析详情
     */
    @ApiAction
    @Operation(summary = "查询变更分析详情", description = "查询变更分析详情（含影响范围与关联提交）")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在")
    })
    public R<ChangeAnalysisDetailVO> getDetail(
            @RequestParam Long id) {
        return R.ok(changeAnalysisApplicationService.getDetail(
                ChangeAnalysisDetailQuery.builder().analysisId(id).build()));
    }

    /**
     * 查询变更分析差异
     *
     * @param id 分析 ID
     * @return 脱敏补丁与截断标记
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_READ)
    @Operation(summary = "查询变更分析差异", description = """
            返回落库的脱敏补丁文本与是否截断，供 Agent 只读工具与详情展示复用；
            旧分析没有补丁时返回空字符串，分析不存在返回 6001
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在")
    })
    public R<ChangeAnalysisDiffVO> getDiff(
            @RequestParam Long id) {
        return R.ok(changeAnalysisApplicationService.getDiff(id));
    }

    /**
     * 分页查询风险评估
     *
     * @param repoId    仓库 ID
     * @param branch    分支名
     * @param riskLevel 生效风险等级
     * @param pageNum   页码
     * @param pageSize  每页条数
     * @return 风险评估分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_READ)
    @Operation(summary = "分页查询风险评估", description = "分页查询已完成变更分析的风险评分与风险因素，按风险分数倒序")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "分页参数或风险等级不合法")
    })
    public R<PageResult<RiskAssessmentVO>> pageRiskAssessment(
            @RequestParam(required = false) Long repoId,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize) {
        RiskAssessmentPageQuery query = RiskAssessmentPageQuery.builder()
                .repoId(repoId)
                .branch(branch)
                .riskLevel(riskLevel)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();
        return R.ok(changeAnalysisApplicationService.pageRiskAssessment(query));
    }

    /**
     * 调整风险等级
     *
     * @param id      分析 ID
     * @param command 调整风险等级命令
     * @return 操作结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_WRITE)
    @Operation(summary = "调整风险等级", description = "人工调整变更分析的风险等级并记录调整原因")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "调整成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在、风险等级或参数不合法")
    })
    public R<Void> adjustRiskLevel(
            @RequestParam Long id,
            @Valid @RequestBody AdjustRiskLevelCommand command) {
        // 以路径 ID 为准，覆盖请求体中的分析 ID
        command.setAnalysisId(id);
        changeAnalysisApplicationService.adjustRiskLevel(command);
        return R.ok();
    }

    /**
     * 分页查询受影响用例
     *
     * @param id             分析 ID
     * @param affectedType   影响类型
     * @param handlingStatus 处理状态
     * @param keyword        用例编号/名称关键字
     * @param pageNum        页码
     * @param pageSize       每页条数
     * @return 受影响用例分页结果
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_READ)
    @Operation(summary = "分页查询受影响用例", description = "分页查询变更分析关联的受影响用例，含影响类型、自动化状态与推荐动作")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在、分页参数或枚举值不合法")
    })
    public R<PageResult<AffectedCaseVO>> pageAffectedCases(
            @RequestParam Long id,
            @RequestParam(required = false) String affectedType,
            @RequestParam(required = false) String handlingStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = DEFAULT_PAGE_NUM_VALUE) int pageNum,
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE_VALUE) int pageSize) {
        AffectedCasePageQuery query = AffectedCasePageQuery.builder()
                .analysisId(id)
                .affectedType(affectedType)
                .handlingStatus(handlingStatus)
                .keyword(keyword)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();
        return R.ok(changeAnalysisApplicationService.pageAffectedCases(query));
    }

    /**
     * 生成回归任务
     *
     * @param id      分析 ID
     * @param command 生成回归任务命令，可为空
     * @return 新任务 ID，以字符串返回避免雪花 ID 在 JS 端丢精度
     */
    @ApiAction
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_WRITE)
    @Operation(summary = "生成回归任务", description = "按变更分析已圈选的用例创建待执行回归任务，只创建任务不触发执行")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "创建成功"),
            @ApiResponse(responseCode = "500", description = "变更分析不存在或未圈选到可用用例")
    })
    public R<String> createRegressionTask(
            @RequestParam Long id,
            @RequestBody(required = false) CreateRegressionTaskCommand command) {
        CreateRegressionTaskCommand target = Objects.isNull(command)
                ? CreateRegressionTaskCommand.builder().build() : command;
        // 以路径 ID 为准，覆盖请求体中的分析 ID
        target.setAnalysisId(id);
        return R.ok(String.valueOf(changeAnalysisApplicationService.createRegressionTask(target)));
    }

    /**
     * 维护影响范围圈选
     *
     * @param id        分析 ID
     * @param operation 操作类型：selection_update、add_manual、remove_manual、reset_auto
     * @param payload   圈选维护参数
     * @return 调整条目数、新增范围 ID 或空结果
     */
    @ApiAction("scopeSelection")
    @PreAuthorize(PermissionConstant.HAS_ANALYSIS_WRITE)
    @AuditLog(module = "code_analysis", action = "scope", targetType = "affected_scope")
    @Operation(summary = "维护影响范围圈选", description = "统一处理批量调整、人工新增、删除人工范围与恢复自动结论")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "500", description = "分析或影响范围不存在、操作类型不支持或参数不合法")
    })
    public R<?> maintainScopeSelection(
            @AuditTargetId @RequestParam Long id,
            @AuditActionParam @RequestParam String operation,
            JsonNode payload) {
        return switch (operation) {
            case "selection_update" -> {
                UpdateScopeSelectionCommand command = convert(payload, UpdateScopeSelectionCommand.class);
                command.setAnalysisId(id);
                yield R.ok(changeAnalysisApplicationService.updateScopeSelection(command));
            }
            case "add_manual" -> {
                AddManualScopeCommand command = convert(payload, AddManualScopeCommand.class);
                command.setAnalysisId(id);
                yield R.ok(String.valueOf(changeAnalysisApplicationService.addManualScope(command)));
            }
            case "remove_manual" -> {
                Long scopeId = requiredScopeId(payload);
                changeAnalysisApplicationService.removeManualScope(ScopeSelectionTargetCommand.builder()
                        .analysisId(id).scopeId(scopeId).build());
                yield R.ok();
            }
            case "reset_auto" -> {
                Long scopeId = requiredScopeId(payload);
                changeAnalysisApplicationService.resetScopeSelection(ScopeSelectionTargetCommand.builder()
                        .analysisId(id).scopeId(scopeId).build());
                yield R.ok();
            }
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的圈选维护操作：" + operation);
        };
    }

    /**
     * 读取影响范围 ID
     *
     * @param payload 请求参数
     * @return 影响范围 ID
     */
    private Long requiredScopeId(JsonNode payload) {
        if (Objects.isNull(payload) || !payload.hasNonNull("scopeId")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "影响范围 ID 不能为空");
        }
        return payload.get("scopeId").asLong();
    }

    /**
     * 转换并校验圈选命令
     *
     * @param payload 原始请求体
     * @param type    命令类型
     * @param <T>     命令泛型
     * @return 校验后的命令
     */
    private <T> T convert(JsonNode payload, Class<T> type) {
        T command;
        try {
            command = objectMapper.treeToValue(payload, type);
        } catch (RuntimeException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "圈选维护参数格式错误", exception);
        }
        Set<ConstraintViolation<T>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return command;
    }
}
