package com.dwl.service.system.application.handler.dict;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.repository.DictTypeRepository;
import com.dwl.service.system.application.command.dict.UpdateDictTypeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新字典类型命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成更新字典类型用例 (信息 + 编码 + 状态)
 * 流程：加载聚合根 -> 编码变更时判重 -> 更新信息 -> enable()/disable() -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        更新字典类型命令处理器
        
        应用层写操作处理器，负责编排领域对象完成更新字典类型用例 (信息 + 编码 + 状态)
        流程：加载聚合根 -> 编码变更时判重 -> 更新信息 -> enable()/disable() -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateDictTypeCommandHandler {

    private final DictTypeRepository dictTypeRepository;

    /**
     * 处理更新字典类型命令
     *
     * @param command 更新字典类型命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateDictTypeCommand command) {
        // 1. 加载聚合根
        DictType dictType = dictTypeRepository.findById(command.getDictTypeId());
        if (Objects.isNull(dictType)) {
            throw new BusinessException(ErrorCode.DICT_TYPE_NOT_FOUND);
        }

        // 2. 字典类型编码变更时判重并更新
        if (StringUtils.isNotNull(command.get(DictType::getDictType))
                && !command.get(DictType::getDictType).equals(dictType.getDictType())) {
            if (dictTypeRepository.existsByDictType(command.get(DictType::getDictType))) {
                throw new BusinessException(ErrorCode.DICT_TYPE_CODE_EXISTS);
            }
            dictType.setDictType(command.get(DictType::getDictType));
        }

        // 3. 更新名称与备注 (仅更新非空字段)
        if (StringUtils.isNotNull(command.get(DictType::getDictName))) {
            dictType.setDictName(command.get(DictType::getDictName));
        }
        if (Objects.nonNull(command.getRemark())) {
            dictType.setDescription(command.getRemark());
        }

        // 4. 状态非 null 时启用/禁用 (规则与幂等由聚合根保证)
        dictType.changeStatus(command.get(DictType::getStatus));

        // 5. 仓储保存聚合根
        dictTypeRepository.save(dictType);
        log.info("字典类型已更新：id={}，dictType={}，status={}",
                dictType.getId(), dictType.getDictType(), dictType.getStatus());
    }
}
