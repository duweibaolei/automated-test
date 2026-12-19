package com.dwl.web.system.resource;

import com.dwl.service.system.application.command.dict.*;
import com.dwl.service.system.application.query.dict.DictDataListQuery;
import com.dwl.service.system.application.query.dict.DictTypeDetailQuery;
import com.dwl.service.system.application.query.dict.DictTypePageQuery;
import com.dwl.service.system.application.service.dict.DictApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.common.ActionConstant.*;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_DICT_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_DICT_WRITE;
import static com.dwl.common.constant.system.SystemResourceConstant.DICT;

/**
 * 字典资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
public class DictResourceHandler implements SystemResourceHandler {

    private final DictApplicationService dictApplicationService;
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return DICT;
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
        return switch (request.operation()) {
            case PAGE -> dictApplicationService.page(binder.bindPage(request, DictTypePageQuery.class));
            case DETAIL -> dictApplicationService.getDetail(
                    DictTypeDetailQuery.builder().dictTypeId(binder.requireId(request)).build());
            case LIST -> dictApplicationService.listData(binder.bind(request, DictDataListQuery.class));
            default -> throw binder.unsupported("字典查询", request.operation());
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
        return switch (request.operation()) {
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
            default -> throw binder.unsupported("字典操作", request.operation());
        };
    }
}
