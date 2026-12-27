package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.command.dict.*;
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
public class DictResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link DictApplicationService} */
    private final DictApplicationService dictApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return SystemResourceType.DICT.getCode();
    }

    /**
     * 返回读取权限码
     *
     * @return 读取权限码
     */
    @Override
    public String readAuthority() {
        return SYSTEM_DICT_READ;
    }

    /**
     * 返回写入权限码
     *
     * @return 写入权限码
     */
    @Override
    public String writeAuthority() {
        return SYSTEM_DICT_WRITE;
    }

    /**
     * 处理字典查询操作
     *
     * @param request 系统动作请求
     * @return 查询结果
     */
    @Override
    public Object query(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case PAGE -> dictApplicationService.page(binder.bindPage(request, DictTypePageQuery.class));
            case DETAIL -> dictApplicationService.getDetail(
                    DictTypeDetailQuery.builder().dictTypeId(binder.requireId(request)).build());
            case LIST -> dictApplicationService.listData(binder.bind(request, DictDataListQuery.class));
            case null, default -> throw binder.unsupported("字典查询", request.operation());
        };
    }

    /**
     * 处理字典写入操作
     *
     * @param request 系统动作请求
     * @return 写入结果
     */
    @Override
    public Object command(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case CREATE -> String.valueOf(dictApplicationService.createType(
                    binder.bind(request, CreateDictTypeCommand.class)));
            case UPDATE -> {
                UpdateDictTypeCommand command = binder.bindWithId(
                        request, UpdateDictTypeCommand.class, "dictTypeId");
                dictApplicationService.updateType(command);
                yield null;
            }
            case DELETE -> {
                dictApplicationService.deleteType(DeleteDictTypeCommand.builder()
                        .dictTypeId(binder.requireId(request)).build());
                yield null;
            }
            case ADD_DATA -> {
                SaveDictDataCommand command = binder.bindWithId(
                        request, SaveDictDataCommand.class, "dictTypeId");
                dictApplicationService.addData(command);
                yield null;
            }
            case DELETE_DATA -> {
                dictApplicationService.deleteData(DeleteDictDataCommand.builder()
                        .dictTypeId(binder.requireId(request))
                        .dictDataId(binder.requireDataId(request))
                        .build());
                yield null;
            }
            case null, default -> throw binder.unsupported("字典操作", request.operation());
        };
    }
}
