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
@SystemResource(value = SystemResourceType.ENVIRONMENT,
        readAuthority = SYSTEM_ENV_READ, writeAuthority = SYSTEM_ENV_WRITE)
public class EnvironmentResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link EnvironmentApplicationService} */
    private final EnvironmentApplicationService environmentApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 分页查询环境
     *
     * @param request 系统动作请求
     * @return 环境分页结果
     */
    @ResourceOperation(ActionOperation.PAGE)
    public Object page(SystemActionRequest request) {
        return environmentApplicationService.page(
                binder.bindPage(request, EnvironmentPageQuery.class));
    }

    /**
     * 查询环境详情
     *
     * @param request 系统动作请求
     * @return 环境详情
     */
    @ResourceOperation(ActionOperation.DETAIL)
    public Object detail(SystemActionRequest request) {
        return environmentApplicationService.getDetail(
                EnvironmentDetailQuery.builder().envId(binder.requireId(request)).build());
    }

    /**
     * 创建环境
     *
     * @param request 系统动作请求
     * @return 新环境 ID
     */
    @ResourceOperation(value = ActionOperation.CREATE, write = true)
    public Object create(SystemActionRequest request) {
        return String.valueOf(environmentApplicationService.create(
                binder.bind(request, CreateEnvironmentCommand.class)));
    }

    /**
     * 更新环境
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.UPDATE, write = true)
    public Object update(SystemActionRequest request) {
        UpdateEnvironmentCommand command = binder.bindWithId(
                request, UpdateEnvironmentCommand.class, "envId");
        environmentApplicationService.update(command);
        return null;
    }

    /**
     * 删除环境
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.DELETE, write = true)
    public Object delete(SystemActionRequest request) {
        environmentApplicationService.delete(DeleteEnvironmentCommand.builder()
                .envId(binder.requireId(request)).build());
        return null;
    }
}
