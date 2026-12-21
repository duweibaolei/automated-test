package com.dwl.web.crud;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.exception.BusinessException;
import com.dwl.service.knowledge.application.command.CreateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.DeleteKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.command.UpdateKnowledgeBaseCommand;
import com.dwl.service.knowledge.application.query.KnowledgeBasePageQuery;
import com.dwl.service.knowledge.application.service.KnowledgeApplicationService;
import com.dwl.service.quality.application.command.CreateDefectCommand;
import com.dwl.service.quality.application.command.DefectIdCommand;
import com.dwl.service.quality.application.command.UpdateDefectCommand;
import com.dwl.service.quality.application.query.DefectPageQuery;
import com.dwl.service.quality.application.service.defect.DefectCrudService;
import com.dwl.service.test_management.application.command.dataset.TestDataSetCreateCommand;
import com.dwl.service.test_management.application.command.dataset.TestDataSetUpdateCommand;
import com.dwl.service.test_management.application.command.element.PageElementCreateCommand;
import com.dwl.service.test_management.application.command.element.PageElementUpdateCommand;
import com.dwl.service.test_management.application.command.link.BusinessLinkCreateCommand;
import com.dwl.service.test_management.application.command.link.BusinessLinkUpdateCommand;
import com.dwl.service.test_management.application.command.tag.CaseTagCreateCommand;
import com.dwl.service.test_management.application.command.tag.CaseTagUpdateCommand;
import com.dwl.service.test_management.application.service.BusinessLinkApplicationService;
import com.dwl.service.test_management.application.service.CaseTagApplicationService;
import com.dwl.service.test_management.application.service.PageElementApplicationService;
import com.dwl.service.test_management.application.service.TestDataSetApplicationService;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.common.ActionConstant.RESOURCE_ID_REQUIRED_MESSAGE;
import static com.dwl.common.constant.system.PermissionConstant.*;

/**
 * 通用增删改查动作提供器
 * <p>
 * 只接受显式注册的资源，统一承接列表、创建、更新和删除，避免每个资源重复编写四个 Controller 方法。
 *
 * @Author ByDWL
 */
@Component
@ApiDomain(resource = "crud")
@RequiredArgsConstructor
@Tag(name = "通用增删改查", description = """
        通用增删改查动作提供器
        
        只接受显式注册的资源，统一承接列表、创建、更新和删除，避免每个资源重复编写四个 Controller 方法。
        """)
public class CrudActionProvider implements ApiActionProvider {

    private final ObjectMapper objectMapper;
    private final CaseTagApplicationService caseTagService;
    private final PageElementApplicationService pageElementService;
    private final TestDataSetApplicationService testDataSetService;
    private final BusinessLinkApplicationService businessLinkService;
    private final DefectCrudService defectCrudService;
    private final KnowledgeApplicationService knowledgeService;

    /**
     * 执行通用增删改查
     *
     * @param command 动作命令
     * @return 列表、字符串 ID 或空结果
     */
    @ApiAction("execute")
    @Operation(summary = "执行通用增删改查", description = "按 resource 与 operation 分发到已注册资源；列表返回分页或集合，创建返回字符串 ID，更新和删除返回空")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作完成"),
            @ApiResponse(responseCode = "400", description = "资源或操作类型不支持、动作数据缺失或格式错误"),
            @ApiResponse(responseCode = "403", description = "当前用户缺少资源操作权限")
    })
    public Object execute(@Valid CrudActionCommand command) {
        CrudResource resource = resources().get(command.resource());
        if (Objects.isNull(resource)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的 CRUD 资源：" + command.resource());
        }
        String operation = command.operation();
        if (!Set.of(
                ActionOperation.LIST.getCode(),
                ActionOperation.CREATE.getCode(),
                ActionOperation.UPDATE.getCode(),
                ActionOperation.DELETE.getCode()).contains(operation)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的 CRUD 操作：" + operation);
        }
        ActionOperation action = ActionOperation.fromCode(operation);
        checkAuthority(resource, operation);
        return switch (Objects.requireNonNull(action)) {
            case LIST -> resource.lister().apply(convertData(command, resource.queryType()));
            case CREATE -> String.valueOf(resource.creator().apply(convertData(command, resource.createType())));
            case UPDATE -> {
                requireId(command);
                resource.updater().accept(command.id(), convertData(command, resource.updateType()));
                yield null;
            }
            case DELETE -> {
                requireId(command);
                yield resource.deleter().apply(command.id());
            }
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的 CRUD 操作：" + operation);
        };
    }

    /**
     * 注册允许通用访问的资源
     *
     * @return 资源映射
     */
    private Map<String, CrudResource> resources() {
        return Map.of(
                "caseTag", new CrudResource("caseTag", CASE_READ, CASE_WRITE, Void.class,
                        CaseTagCreateCommand.class, CaseTagUpdateCommand.class,
                        query -> caseTagService.list(),
                        body -> caseTagService.create((CaseTagCreateCommand) body),
                        (id, body) -> caseTagService.update(id, (CaseTagUpdateCommand) body),
                        id -> {
                            caseTagService.delete(id);
                            return null;
                        }),
                "pageElement", new CrudResource("pageElement", CASE_READ, CASE_WRITE, Void.class,
                        PageElementCreateCommand.class, PageElementUpdateCommand.class,
                        query -> pageElementService.list(),
                        body -> pageElementService.create((PageElementCreateCommand) body),
                        (id, body) -> pageElementService.update(id, (PageElementUpdateCommand) body),
                        id -> {
                            pageElementService.delete(id);
                            return null;
                        }),
                "testDataSet", new CrudResource("testDataSet", CASE_READ, CASE_WRITE, Void.class,
                        TestDataSetCreateCommand.class, TestDataSetUpdateCommand.class,
                        query -> testDataSetService.list(),
                        body -> testDataSetService.create((TestDataSetCreateCommand) body),
                        (id, body) -> testDataSetService.update(id, (TestDataSetUpdateCommand) body),
                        id -> {
                            testDataSetService.delete(id);
                            return null;
                        }),
                "businessLink", new CrudResource("businessLink", CASE_READ, CASE_WRITE, Void.class,
                        BusinessLinkCreateCommand.class, BusinessLinkUpdateCommand.class,
                        query -> businessLinkService.list(),
                        body -> businessLinkService.create((BusinessLinkCreateCommand) body),
                        (id, body) -> businessLinkService.update(id, (BusinessLinkUpdateCommand) body),
                        id -> {
                            businessLinkService.delete(id);
                            return null;
                        }),
                "defect", new CrudResource("defect", REPORT_READ, REPORT_WRITE, DefectPageQuery.class,
                        CreateDefectCommand.class, UpdateDefectCommand.class,
                        query -> defectCrudService.pageDefects((DefectPageQuery) query),
                        body -> defectCrudService.createDefect((CreateDefectCommand) body),
                        (id, body) -> {
                            UpdateDefectCommand update = (UpdateDefectCommand) body;
                            update.setDefectId(id);
                            defectCrudService.updateDefect(update);
                        },
                        id -> {
                            defectCrudService.deleteDefect(new DefectIdCommand(id));
                            return null;
                        }),
                "knowledgeBase", new CrudResource("knowledgeBase", KNOWLEDGE_READ, KNOWLEDGE_WRITE,
                        KnowledgeBasePageQuery.class, CreateKnowledgeBaseCommand.class, UpdateKnowledgeBaseCommand.class,
                        query -> knowledgeService.pageKnowledgeBases((KnowledgeBasePageQuery) query),
                        body -> knowledgeService.createKnowledgeBase((CreateKnowledgeBaseCommand) body),
                        (id, body) -> {
                            UpdateKnowledgeBaseCommand update = (UpdateKnowledgeBaseCommand) body;
                            update.setBaseId(id);
                            knowledgeService.updateKnowledgeBase(update);
                        },
                        id -> {
                            knowledgeService.deleteKnowledgeBase(
                                    DeleteKnowledgeBaseCommand.builder()
                                            .baseId(id).build());
                            return null;
                        }));
    }

    /**
     * 转换请求数据，无查询条件的列表允许空对象
     *
     * @param command  动作命令
     * @param dataType 目标类型
     * @return 转换后的命令或查询对象
     */
    private Object convertData(CrudActionCommand command, Class<?> dataType) {
        if (Void.class.equals(dataType)) {
            return null;
        }
        if (Objects.isNull(command.data()) || command.data().isNull()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "动作数据不能为空");
        }
        try {
            return objectMapper.treeToValue(command.data(), dataType);
        } catch (RuntimeException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "CRUD 参数格式错误", exception);
        }
    }

    /**
     * 校验当前用户是否拥有资源权限
     *
     * @param resource  资源定义
     * @param operation 操作类型
     */
    private void checkAuthority(CrudResource resource, String operation) {
        String authority = ActionOperation.LIST.getCode().equals(operation) ? resource.readAuthority() : resource.writeAuthority();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean allowed = Objects.nonNull(authentication) && authentication.getAuthorities().stream()
                .anyMatch(granted -> authority.equals(granted.getAuthority()));
        if (!allowed) {
            throw new AccessDeniedException("缺少资源操作权限：" + authority);
        }
    }

    /**
     * 校验更新和删除必须携带 ID
     *
     * @param command 动作命令
     */
    private void requireId(CrudActionCommand command) {
        if (Objects.isNull(command.id())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, RESOURCE_ID_REQUIRED_MESSAGE);
        }
    }
}
