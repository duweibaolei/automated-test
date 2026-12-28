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
@SystemResource(value = SystemResourceType.ENV_VARIABLE,
        readAuthority = SYSTEM_ENV_READ, writeAuthority = SYSTEM_ENV_WRITE)
public class EnvVariableResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link EnvVariableApplicationService} */
    private final EnvVariableApplicationService envVariableApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 分页查询环境变量
     *
     * @param request 系统动作请求
     * @return 环境变量分页结果
     */
    @ResourceOperation(ActionOperation.PAGE)
    public Object page(SystemActionRequest request) {
        return envVariableApplicationService.page(
                binder.bindPage(request, EnvVariablePageQuery.class));
    }

    /**
     * 创建环境变量
     *
     * @param request 系统动作请求
     * @return 新环境变量 ID
     */
    @ResourceOperation(value = ActionOperation.CREATE, write = true)
    public Object create(SystemActionRequest request) {
        return String.valueOf(envVariableApplicationService.create(
                binder.bind(request, EnvVariableCreateCommand.class)));
    }

    /**
     * 更新环境变量
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.UPDATE, write = true)
    public Object update(SystemActionRequest request) {
        EnvVariableUpdateCommand command = binder.bindWithId(
                request, EnvVariableUpdateCommand.class, "id");
        envVariableApplicationService.update(command);
        return null;
    }

    /**
     * 删除环境变量
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.DELETE, write = true)
    public Object delete(SystemActionRequest request) {
        envVariableApplicationService.delete(EnvVariableDeleteCommand.builder()
                .id(binder.requireId(request)).build());
        return null;
    }
}
