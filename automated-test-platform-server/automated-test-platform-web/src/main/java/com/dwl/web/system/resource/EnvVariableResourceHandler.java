package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.command.envvariable.EnvVariableCreateCommand;
import com.dwl.service.system.application.command.envvariable.EnvVariableDeleteCommand;
import com.dwl.service.system.application.command.envvariable.EnvVariableUpdateCommand;
import com.dwl.service.system.application.query.envvariable.EnvVariablePageQuery;
import com.dwl.service.system.application.service.envvariable.EnvVariableApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_ENV_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_ENV_WRITE;

/**
 * 环境变量资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class EnvVariableResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link EnvVariableApplicationService} */
    private final EnvVariableApplicationService envVariableApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return SystemResourceType.ENV_VARIABLE.getCode();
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
     * 处理环境变量查询操作
     *
     * @param request 系统动作请求
     * @return 查询结果
     */
    @Override
    public Object query(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case PAGE -> envVariableApplicationService.page(binder.bindPage(request, EnvVariablePageQuery.class));
            case null, default -> throw binder.unsupported("环境变量查询", request.operation());
        };
    }

    /**
     * 处理环境变量写入操作
     *
     * @param request 系统动作请求
     * @return 写入结果
     */
    @Override
    public Object command(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case CREATE -> String.valueOf(envVariableApplicationService.create(
                    binder.bind(request, EnvVariableCreateCommand.class)));
            case UPDATE -> {
                EnvVariableUpdateCommand command = binder.bindWithId(
                        request, EnvVariableUpdateCommand.class, "id");
                envVariableApplicationService.update(command);
                yield null;
            }
            case DELETE -> {
                envVariableApplicationService.delete(EnvVariableDeleteCommand.builder()
                        .id(binder.requireId(request)).build());
                yield null;
            }
            case null, default -> throw binder.unsupported("环境变量操作", request.operation());
        };
    }
}
