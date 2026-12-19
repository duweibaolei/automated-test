package com.dwl.service.system.application.handler.dict;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.entity.DictData;
import com.dwl.model.domain.system.repository.DictTypeRepository;
import com.dwl.service.system.application.command.dict.SaveDictDataCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 新增字典数据命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成新增字典数据用例
 * 流程：加载聚合根 -> 聚合根新增数据项 -> 补齐可选字段 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        新增字典数据命令处理器
        
        应用层写操作处理器，负责编排领域对象完成新增字典数据用例
        流程：加载聚合根 -> 聚合根新增数据项 -> 补齐可选字段 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class AddDictDataCommandHandler {

    private final DictTypeRepository dictTypeRepository;

    /**
     * 处理新增字典数据命令
     *
     * @param command 保存字典数据命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(SaveDictDataCommand command) {
        // 1. 加载聚合根
        DictType dictType = dictTypeRepository.findById(command.getDictTypeId());
        if (Objects.isNull(dictType)) {
            throw new BusinessException(ErrorCode.DICT_TYPE_NOT_FOUND);
        }

        // 2. 调用聚合根方法新增数据项，备注与状态由聚合根一次性构造
        dictType.addDictData(command.get(DictData::getDictLabel), command.get(DictData::getDictValue),
                command.getSort(), null, command.getRemark(), command.get(DictData::getStatus));

        // 3. 仓储保存 (聚合根整体持久化，新增数据项落库)
        dictTypeRepository.save(dictType);
        log.info("字典数据已新增：dictTypeId={}，dictType={}，dictValue={}",
                dictType.getId(), dictType.getDictType(), command.get(DictData::getDictValue));
    }
}
