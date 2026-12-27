package com.dwl.web.test_management.controller;

import com.dwl.common.audit.AuditActionParam;
import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.action.ActionTargetType;
import com.dwl.common.exception.BusinessException;
import com.dwl.service.test_management.application.command.testcase.dataset.BindCaseDataSetsCommand;
import com.dwl.service.test_management.application.command.testcase.dataset.UnbindCaseDataSetsCommand;
import com.dwl.service.test_management.application.command.testcase.link.BindCaseLinksCommand;
import com.dwl.service.test_management.application.command.testcase.link.UnbindCaseLinksCommand;
import com.dwl.service.test_management.application.command.testcase.tag.BatchBindCaseTagsCommand;
import com.dwl.service.test_management.application.command.testcase.tag.BindCaseTagsCommand;
import com.dwl.service.test_management.application.command.testcase.tag.UnbindCaseTagsCommand;
import com.dwl.service.test_management.application.service.testcase.relation.TestCaseRelationService;
import com.dwl.service.test_management.application.service.testcase.relation.TestCaseTagService;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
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
 * 测试用例关联关系动作提供器
 * <p>
 * 统一承接标签、业务链路和测试数据集的批量绑定、绑定、解绑与清空动作。
 *
 * @Author ByDWL
 */
@ApiDomain(resource = "testCase")
@RequiredArgsConstructor
@PreAuthorize(PermissionConstant.HAS_CASE_WRITE)
@Tag(name = "测试用例关联关系动作", description = """
        测试用例关联关系动作提供器
        
        统一承接标签、业务链路和测试数据集的批量绑定、绑定、解绑与清空动作。
        """)
public class TestCaseRelationActionProvider implements ApiActionProvider {

    /** 协作依赖：{@link TestCaseTagService} */
    private final TestCaseTagService testCaseTagService;
    /** 协作依赖：{@link TestCaseRelationService} */
    private final TestCaseRelationService testCaseRelationService;
    /** 协作依赖：{@link ObjectMapper} */
    private final ObjectMapper objectMapper;
    /** 协作依赖：{@link Validator} */
    private final Validator validator;

    /**
     * 维护用例关联关系
     *
     * @param caseId    用例 ID，批量绑定标签时可为空
     * @param target    关联对象类型：tag、link、dataSet
     * @param operation 维护操作：batch_bind、bind、unbind、clear
     * @param payload   关联维护参数
     * @return 批量绑定时返回实际绑定用例数，其余操作返回空
     */
    @ApiAction("relation")
    @AuditLog(module = "test_management", action = "case", targetType = "test_case")
    @Operation(summary = "维护用例关联关系", description = "按 target 维护标签、业务链路或测试数据集；operation 支持 batch_bind、bind、unbind、clear")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "关联维护完成"),
            @ApiResponse(responseCode = "400", description = "关联对象或操作类型不支持、关联参数校验失败")
    })
    public Object relation(
            @AuditTargetId @RequestParam(required = false) Long caseId,
            @AuditActionParam @RequestParam String target,
            @AuditActionParam @RequestParam String operation,
            JsonNode payload) {
        ActionTargetType targetType = ActionTargetType.fromCode(target);
        return switch (targetType) {
            case TAG -> maintainTags(caseId, operation, payload);
            case LINK -> maintainLinks(caseId, operation, payload);
            case DATA_SET -> maintainDataSets(caseId, operation, payload);
            case null, default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的用例关联对象：" + target);
        };
    }

    /**
     * 维护用例标签
     *
     * @param caseId    用例 ID
     * @param operation 操作类型
     * @param payload   操作参数
     * @return 批量绑定数量或空
     */
    private Object maintainTags(Long caseId, String operation, JsonNode payload) {
        ActionOperation action = ActionOperation.fromCode(operation);
        return switch (Objects.requireNonNull(action)) {
            case BATCH_BIND -> testCaseTagService.batchBindTags(
                    convert(payload, BatchBindCaseTagsCommand.class, null));
            case BIND -> {
                testCaseTagService.bindTags(convert(payload, BindCaseTagsCommand.class, caseId));
                yield null;
            }
            case UNBIND, CLEAR -> {
                testCaseTagService.unbindTags(convert(payload, UnbindCaseTagsCommand.class, caseId));
                yield null;
            }
            default -> unsupportedOperation(operation);
        };
    }

    /**
     * 维护用例业务链路
     *
     * @param caseId    用例 ID
     * @param operation 操作类型
     * @param payload   操作参数
     * @return 空结果
     */
    private Object maintainLinks(Long caseId, String operation, JsonNode payload) {
        ActionOperation action = ActionOperation.fromCode(operation);
        switch (Objects.requireNonNull(action)) {
            case BIND -> testCaseRelationService.bindLinks(convert(payload, BindCaseLinksCommand.class, caseId));
            case UNBIND, CLEAR -> testCaseRelationService.unbindLinks(
                    convert(payload, UnbindCaseLinksCommand.class, caseId));
            default -> unsupportedOperation(operation);
        }
        return null;
    }

    /**
     * 维护用例测试数据集
     *
     * @param caseId    用例 ID
     * @param operation 操作类型
     * @param payload   操作参数
     * @return 空结果
     */
    private Object maintainDataSets(Long caseId, String operation, JsonNode payload) {
        ActionOperation action = ActionOperation.fromCode(operation);
        switch (Objects.requireNonNull(action)) {
            case BIND -> testCaseRelationService.bindDataSets(
                    convert(payload, BindCaseDataSetsCommand.class, caseId));
            case UNBIND, CLEAR -> testCaseRelationService.unbindDataSets(
                    convert(payload, UnbindCaseDataSetsCommand.class, caseId));
            default -> unsupportedOperation(operation);
        }
        return null;
    }

    /**
     * 转换并校验关联命令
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
        if (Objects.nonNull(caseId)) {
            body.put("caseId", caseId);
        }
        T command;
        try {
            command = objectMapper.treeToValue(body, type);
        } catch (RuntimeException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用例关联参数格式错误", exception);
        }
        Set<ConstraintViolation<T>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return command;
    }

    /**
     * 抛出不支持操作异常
     *
     * @param operation 操作类型
     * @return 无返回值，始终抛出异常
     */
    private Object unsupportedOperation(String operation) {
        throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的用例关联操作：" + operation);
    }
}
