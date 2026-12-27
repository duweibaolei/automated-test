package com.dwl.service.system.application.service.dict;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.entity.DictData;
import com.dwl.service.system.application.command.dict.CreateDictTypeCommand;
import com.dwl.service.system.application.command.dict.DeleteDictDataCommand;
import com.dwl.service.system.application.command.dict.DeleteDictTypeCommand;
import com.dwl.service.system.application.command.dict.SaveDictDataCommand;
import com.dwl.service.system.application.command.dict.UpdateDictTypeCommand;
import com.dwl.service.system.application.handler.dict.command.data.AddDictDataCommandHandler;
import com.dwl.service.system.application.handler.dict.command.type.CreateDictTypeCommandHandler;
import com.dwl.service.system.application.handler.dict.command.data.DeleteDictDataCommandHandler;
import com.dwl.service.system.application.handler.dict.command.type.DeleteDictTypeCommandHandler;
import com.dwl.service.system.application.handler.dict.command.type.UpdateDictTypeCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 字典写操作应用服务
 * <p>
 * 负责字典类型与字典数据写操作的 CommandHandler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        字典写操作应用服务
        
        负责字典类型与字典数据写操作的 CommandHandler 编排，不包含业务规则
        """)
public class DictCommandService implements ApplicationService {

    /** 协作依赖：{@link CreateDictTypeCommandHandler} */
    private final CreateDictTypeCommandHandler createDictTypeCommandHandler;
    /** 协作依赖：{@link UpdateDictTypeCommandHandler} */
    private final UpdateDictTypeCommandHandler updateDictTypeCommandHandler;
    /** 协作依赖：{@link DeleteDictTypeCommandHandler} */
    private final DeleteDictTypeCommandHandler deleteDictTypeCommandHandler;
    /** 协作依赖：{@link AddDictDataCommandHandler} */
    private final AddDictDataCommandHandler addDictDataCommandHandler;
    /** 协作依赖：{@link DeleteDictDataCommandHandler} */
    private final DeleteDictDataCommandHandler deleteDictDataCommandHandler;

    /**
     * 创建字典类型
     *
     * @param command 创建字典类型命令
     * @return 新字典类型 ID
     */
    public Long createType(CreateDictTypeCommand command) {
        log.info("创建字典类型：dictType={}", command.get(DictType::getDictType));
        return createDictTypeCommandHandler.handle(command);
    }

    /**
     * 更新字典类型 (编码/名称/状态/备注)
     *
     * @param command 更新字典类型命令
     */
    public void updateType(UpdateDictTypeCommand command) {
        log.info("更新字典类型：dictTypeId={}", command.getDictTypeId());
        updateDictTypeCommandHandler.handle(command);
    }

    /**
     * 删除字典类型 (逻辑删除)
     *
     * @param command 删除字典类型命令
     */
    public void deleteType(DeleteDictTypeCommand command) {
        log.info("删除字典类型：dictTypeId={}", command.getDictTypeId());
        deleteDictTypeCommandHandler.handle(command);
    }

    /**
     * 新增字典数据
     *
     * @param command 保存字典数据命令
     */
    public void addData(SaveDictDataCommand command) {
        log.info("新增字典数据：dictTypeId={}，dictValue={}",
                command.getDictTypeId(), command.get(DictData::getDictValue));
        addDictDataCommandHandler.handle(command);
    }

    /**
     * 删除字典数据
     *
     * @param command 删除字典数据命令
     */
    public void deleteData(DeleteDictDataCommand command) {
        log.info("删除字典数据：dictTypeId={}，dictDataId={}",
                command.getDictTypeId(), command.getDictDataId());
        deleteDictDataCommandHandler.handle(command);
    }
}