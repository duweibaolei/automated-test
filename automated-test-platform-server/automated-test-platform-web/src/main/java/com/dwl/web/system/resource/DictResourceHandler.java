package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.command.dict.CreateDictTypeCommand;
import com.dwl.service.system.application.command.dict.DeleteDictDataCommand;
import com.dwl.service.system.application.command.dict.DeleteDictTypeCommand;
import com.dwl.service.system.application.command.dict.SaveDictDataCommand;
import com.dwl.service.system.application.command.dict.UpdateDictTypeCommand;
import com.dwl.service.system.application.query.dict.DictDataListQuery;
import com.dwl.service.system.application.query.dict.DictTypeDetailQuery;
import com.dwl.service.system.application.query.dict.DictTypePageQuery;
import com.dwl.service.system.application.service.dict.DictApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_DICT_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_DICT_WRITE;

/**
 * 字典资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
@SystemResource(value = SystemResourceType.DICT,
        readAuthority = SYSTEM_DICT_READ, writeAuthority = SYSTEM_DICT_WRITE)
public class DictResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link DictApplicationService} */
    private final DictApplicationService dictApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 分页查询字典类型
     *
     * @param request 系统动作请求
     * @return 字典类型分页结果
     */
    @ResourceOperation(ActionOperation.PAGE)
    public Object page(SystemActionRequest request) {
        return dictApplicationService.page(binder.bindPage(request, DictTypePageQuery.class));
    }

    /**
     * 查询字典类型详情
     *
     * @param request 系统动作请求
     * @return 字典类型详情
     */
    @ResourceOperation(ActionOperation.DETAIL)
    public Object detail(SystemActionRequest request) {
        return dictApplicationService.getDetail(
                DictTypeDetailQuery.builder().dictTypeId(binder.requireId(request)).build());
    }

    /**
     * 查询字典数据列表
     *
     * @param request 系统动作请求
     * @return 字典数据列表
     */
    @ResourceOperation(ActionOperation.LIST)
    public Object list(SystemActionRequest request) {
        return dictApplicationService.listData(binder.bind(request, DictDataListQuery.class));
    }

    /**
     * 创建字典类型
     *
     * @param request 系统动作请求
     * @return 新字典类型 ID
     */
    @ResourceOperation(value = ActionOperation.CREATE, write = true)
    public Object create(SystemActionRequest request) {
        return String.valueOf(dictApplicationService.createType(
                binder.bind(request, CreateDictTypeCommand.class)));
    }

    /**
     * 更新字典类型
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.UPDATE, write = true)
    public Object update(SystemActionRequest request) {
        UpdateDictTypeCommand command = binder.bindWithId(
                request, UpdateDictTypeCommand.class, "dictTypeId");
        dictApplicationService.updateType(command);
        return null;
    }

    /**
     * 删除字典类型
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.DELETE, write = true)
    public Object delete(SystemActionRequest request) {
        dictApplicationService.deleteType(DeleteDictTypeCommand.builder()
                .dictTypeId(binder.requireId(request)).build());
        return null;
    }

    /**
     * 新增字典数据
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.ADD_DATA, write = true)
    public Object addData(SystemActionRequest request) {
        SaveDictDataCommand command = binder.bindWithId(
                request, SaveDictDataCommand.class, "dictTypeId");
        dictApplicationService.addData(command);
        return null;
    }

    /**
     * 删除字典数据
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.DELETE_DATA, write = true)
    public Object deleteData(SystemActionRequest request) {
        dictApplicationService.deleteData(DeleteDictDataCommand.builder()
                .dictTypeId(binder.requireId(request))
                .dictDataId(binder.requireDataId(request))
                .build());
        return null;
    }
}
