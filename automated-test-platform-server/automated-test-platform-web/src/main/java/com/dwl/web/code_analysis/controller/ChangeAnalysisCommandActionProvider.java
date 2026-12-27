package com.dwl.web.code_analysis.controller;

import com.dwl.common.audit.AuditActionParam;
import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.R;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.service.code_analysis.application.command.scope.AddManualScopeCommand;
import com.dwl.service.code_analysis.application.command.analysis.AdjustRiskLevelCommand;
import com.dwl.service.code_analysis.application.command.analysis.CreateChangeAnalysisCommand;
import com.dwl.service.code_analysis.application.command.analysis.CreateRegressionTaskCommand;
import com.dwl.service.code_analysis.application.command.scope.ScopeSelectionTargetCommand;
import com.dwl.service.code_analysis.application.command.scope.UpdateScopeSelectionCommand;
import com.dwl.service.code_analysis.application.service.ChangeAnalysisCommandService;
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

import java.util.Objects;
import java.util.Set;

/**
 * 变更分析写操作动作提供器
 * <p>
 * 代码分析域变更分析的写操作动作，动作编码沿用 changeAnalysis.*；
 * 仅依赖 ChangeAnalysisCommandService，读操作见 {@link ChangeAnalysisQueryActionProvider}
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "changeAnalysis")
@RequiredArgsConstructor
@Tag(name = "变更分析", description = """
        变更分析写操作动作提供器
        
        代码分析域变更分析的写操作动作，动作编码沿用 changeAnalysis.*；
        仅依赖 ChangeAnalysisCommandService，读操作见 ChangeAnalysisQueryActionProvider
        """)
public class ChangeAnalysisCommandActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link ChangeAnalysisCommandService} */
    private final ChangeAnalysisCommandService changeAnalysisCommandService;
    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;
    /** 协作依赖：{@link Validator} */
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
        return R.ok(String.valueOf(changeAnalysisCommandService.create(command)));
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
        changeAnalysisCommandService.adjustRiskLevel(command);
        return R.ok();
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
        return R.ok(String.valueOf(changeAnalysisCommandService.createRegressionTask(target)));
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
                yield R.ok(changeAnalysisCommandService.updateScopeSelection(command));
            }
            case "add_manual" -> {
                AddManualScopeCommand command = convert(payload, AddManualScopeCommand.class);
                command.setAnalysisId(id);
                yield R.ok(String.valueOf(changeAnalysisCommandService.addManualScope(command)));
            }
            case "remove_manual" -> {
                Long scopeId = requiredScopeId(payload);
                changeAnalysisCommandService.removeManualScope(ScopeSelectionTargetCommand.builder()
                        .analysisId(id).scopeId(scopeId).build());
                yield R.ok();
            }
            case "reset_auto" -> {
                Long scopeId = requiredScopeId(payload);
                changeAnalysisCommandService.resetScopeSelection(ScopeSelectionTargetCommand.builder()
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
