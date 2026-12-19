package com.dwl.service.system.application.handler.dict;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.repository.DictTypeRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.system.application.command.dict.CreateDictTypeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 创建字典类型命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成创建字典类型用例
 * 流程：校验字典类型编码唯一 -> 聚合根工厂方法 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        创建字典类型命令处理器
        
        应用层写操作处理器，负责编排领域对象完成创建字典类型用例
        流程：校验字典类型编码唯一 -> 聚合根工厂方法 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateDictTypeCommandHandler {

    private final DictTypeRepository dictTypeRepository;

    /**
     * 处理创建字典类型命令
     *
     * @param command 创建字典类型命令
     * @return 新字典类型 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateDictTypeCommand command) {
        // 1. 校验字典类型编码唯一
        if (dictTypeRepository.existsByDictType(command.get(DictType::getDictType))) {
            throw new BusinessException(ErrorCode.DICT_TYPE_CODE_EXISTS);
        }

        // 2. 工厂方法创建聚合根
        DictType dictType = DictType.create(command.get(DictType::getDictType),
                command.get(DictType::getDictName), command.getRemark(), SecurityUtil.getCurrentUserId());

        // 3. 状态非 null 时按入参启用/禁用 (规则与幂等由聚合根保证)
        dictType.changeStatus(command.get(DictType::getStatus));

        // 4. 仓储保存
        dictTypeRepository.save(dictType);
        log.info("字典类型已创建：id={}，dictType={}", dictType.getId(), dictType.getDictType());
        return dictType.getId();
    }
}
