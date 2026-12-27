package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.command.environment.CreateEnvironmentCommand;
import com.dwl.service.system.application.command.environment.DeleteEnvironmentCommand;
import com.dwl.service.system.application.command.environment.UpdateEnvironmentCommand;
import com.dwl.service.system.application.query.environment.EnvironmentDetailQuery;
import com.dwl.service.system.application.query.environment.EnvironmentPageQuery;
import com.dwl.service.system.application.service.environment.EnvironmentApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_ENV_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_ENV_WRITE;

/**
 * 环境资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class EnvironmentResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link EnvironmentApplicationService} */
    private final EnvironmentApplicationService environmentApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return SystemResourceType.ENVIRONMENT.getCode();
    }

    /**
     * 返回读取权限码
     *
     * @return 读取权限码
     */
    @Override
    public String readAuthority() {
        return SYSTEM_ENV_READ;
    }

    /**
     * 返回写入权限码
     *
     * @return 写入权限码
     */
    @Override
    public String writeAuthority() {
        return SYSTEM_ENV_WRITE;
    }

    /**
     * 处理环境查询操作
     *
     * @param request 系统动作请求
     * @return 查询结果
     */
    @Override
    public Object query(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case PAGE -> environmentApplicationService.page(
                    binder.bindPage(request, EnvironmentPageQuery.class));
            case DETAIL -> environmentApplicationService.getDetail(
                    EnvironmentDetailQuery.builder().envId(binder.requireId(request)).build());
            case null, default -> throw binder.unsupported("环境查询", request.operation());
        };
    }

    /**
     * 处理环境写入操作
     *
     * @param request 系统动作请求
     * @return 写入结果
     */
    @Override
    public Object command(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case CREATE -> String.valueOf(environmentApplicationService.create(
                    binder.bind(request, CreateEnvironmentCommand.class)));
            case UPDATE -> {
                UpdateEnvironmentCommand command = binder.bindWithId(
                        request, UpdateEnvironmentCommand.class, "envId");
                environmentApplicationService.update(command);
                yield null;
            }
            case DELETE -> {
                environmentApplicationService.delete(DeleteEnvironmentCommand.builder()
                        .envId(binder.requireId(request)).build());
                yield null;
            }
            case null, default -> throw binder.unsupported("环境操作", request.operation());
        };
    }
}
