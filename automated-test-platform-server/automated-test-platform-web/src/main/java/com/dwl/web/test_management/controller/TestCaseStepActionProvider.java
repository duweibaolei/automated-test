package com.dwl.web.test_management.controller;

import com.dwl.common.audit.AuditActionParam;
import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.exception.BusinessException;
import com.dwl.service.test_management.application.command.testcase.step.CreateCaseStepCommand;
import com.dwl.service.test_management.application.command.testcase.step.DeleteCaseStepCommand;
import com.dwl.service.test_management.application.command.testcase.step.ReorderCaseStepsCommand;
import com.dwl.service.test_management.application.command.testcase.step.UpdateCaseStepCommand;
import com.dwl.service.test_management.application.command.testcase.version.RollbackCaseVersionCommand;
import com.dwl.service.test_management.application.service.testcase.step.TestCaseStepService;
import com.dwl.service.test_management.application.service.testcase.version.TestCaseVersionService;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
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
import org.springframework.web.bind.annotation.RequestParam;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Objects;
import java.util.Set;

/**
 * 测试用例步骤与版本动作提供器
 * <p>
 * 步骤新增、更新、删除和排序合并为统一维护动作，版本回滚保持独立。
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "testCase")
@RequiredArgsConstructor
@PreAuthorize(PermissionConstant.HAS_CASE_WRITE)
@Tag(name = "测试用例步骤与版本动作", description = """
        测试用例步骤与版本动作提供器
        
        步骤新增、更新、删除和排序合并为统一维护动作，版本回滚保持独立。
        """)
public class TestCaseStepActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link TestCaseStepService} */
    private final TestCaseStepService testCaseStepService;
    /** 协作依赖：{@link TestCaseVersionService} */
    private final TestCaseVersionService testCaseVersionService;
    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;
    /** 协作依赖：{@link Validator} */
    private final Validator validator;

    /**
     * 维护用例步骤
     *
     * @param caseId    用例 ID
     * @param operation 步骤操作：create、update、delete、reorder
     * @param payload   步骤参数
     * @return 新增步骤时返回步骤 ID，其余操作返回空
     */
    @ApiAction("step")
    @AuditLog(module = "test_management", action = "case_step", targetType = "case_step")
    @Operation(summary = "维护用例步骤", description = "按 operation 执行步骤新增、更新、删除或排序；新增返回步骤 ID，其余操作返回空")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "步骤维护完成"),
            @ApiResponse(responseCode = "400", description = "操作类型不支持或步骤参数校验失败")
    })
    public Object maintainStep(
            @AuditTargetId @RequestParam Long caseId,
            @AuditActionParam @RequestParam String operation,
            JsonNode payload) {
        ActionOperation action = ActionOperation.fromCode(operation);
        return switch (Objects.requireNonNull(action)) {
            case CREATE -> {
                CreateCaseStepCommand command = convert(payload, CreateCaseStepCommand.class, caseId);
                yield String.valueOf(testCaseStepService.createStep(command));
            }
            case UPDATE -> {
                testCaseStepService.updateStep(convert(payload, UpdateCaseStepCommand.class, caseId));
                yield null;
            }
            case DELETE -> {
                testCaseStepService.deleteStep(convert(payload, DeleteCaseStepCommand.class, caseId));
                yield null;
            }
            case REORDER -> {
                testCaseStepService.reorderSteps(convert(payload, ReorderCaseStepsCommand.class, caseId));
                yield null;
            }
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的步骤操作：" + operation);
        };
    }

    /**
     * 回滚用例到指定历史版本
     *
     * @param command 版本回滚命令
     */
    @ApiAction("rollbackVersion")
    @AuditLog(module = "test_management", action = "case_version_rollback", targetType = "test_case")
    @Operation(summary = "回滚用例版本", description = "将用例恢复到指定历史版本，回滚动作本身记录为新的版本")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "回滚完成"),
            @ApiResponse(responseCode = "400", description = "版本参数校验失败")
    })
    public void rollbackVersion(@AuditTargetId @Valid RollbackCaseVersionCommand command) {
        testCaseVersionService.rollbackVersion(command);
    }

    /**
     * 转换并校验步骤命令
     *
     * @param payload 原始请求体
     * @param type    命令类型
     * @param caseId  用例 ID
     * @param <T>     命令泛型
     * @return 校验后的命令
     */
    private <T> T convert(JsonNode payload, Class<T> type, Long caseId) {
        ObjectNode body = Objects.nonNull(payload) && payload.isObject()
                ? (ObjectNode) payload : objectMapper.createObjectNode();
        body.put("caseId", caseId);
        T command;
        try {
            command = objectMapper.treeToValue(body, type);
        } catch (RuntimeException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例步骤参数格式错误", exception);
        }
        Set<ConstraintViolation<T>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return command;
    }
}
