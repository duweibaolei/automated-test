package com.dwl.service.system.application.handler.dict;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.entity.DictData;
import com.dwl.model.domain.system.repository.DictTypeRepository;
import com.dwl.service.system.application.command.dict.DeleteDictDataCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除字典数据命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成删除字典数据用例
 * 流程：加载聚合根 -> 定位数据项 -> 聚合根移除数据项 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        删除字典数据命令处理器
        
        应用层写操作处理器，负责编排领域对象完成删除字典数据用例
        流程：加载聚合根 -> 定位数据项 -> 聚合根移除数据项 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteDictDataCommandHandler {

    private final DictTypeRepository dictTypeRepository;

    /**
     * 处理删除字典数据命令
     *
     * @param command 删除字典数据命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteDictDataCommand command) {
        // 1. 加载聚合根 (含数据项)
        DictType dictType = dictTypeRepository.findById(command.getDictTypeId());
        if (Objects.isNull(dictType)) {
            throw new BusinessException(ErrorCode.DICT_TYPE_NOT_FOUND);
        }

        // 2. 定位待删除的数据项
        DictData target = dictType.getDictDataList().stream()
                .filter(data -> command.getDictDataId().equals(data.getId()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.DICT_DATA_NOT_FOUND));

        // 3. 调用聚合根方法移除数据项
        dictType.removeDictData(target.getDictValue());

        // 4. 仓储保存 (按差集清理已移除的数据项)
        dictTypeRepository.save(dictType);
        log.info("字典数据已删除：dictTypeId={}，dictDataId={}，dictValue={}",
                dictType.getId(), command.getDictDataId(), target.getDictValue());
    }
}
