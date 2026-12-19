package com.dwl.service.system.application.handler.dict;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.repository.DictTypeRepository;
import com.dwl.service.system.application.command.dict.DeleteDictTypeCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除字典类型命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成删除字典类型用例
 * 流程：加载聚合根 -> 聚合根逻辑删除 -> 仓储保存 (级联清理数据项)
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        删除字典类型命令处理器
        
        应用层写操作处理器，负责编排领域对象完成删除字典类型用例
        流程：加载聚合根 -> 聚合根逻辑删除 -> 仓储保存 (级联清理数据项)
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteDictTypeCommandHandler {

    private final DictTypeRepository dictTypeRepository;

    /**
     * 处理删除字典类型命令 (逻辑删除)
     *
     * @param command 删除字典类型命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteDictTypeCommand command) {
        // 1. 加载聚合根
        DictType dictType = dictTypeRepository.findById(command.getDictTypeId());
        if (Objects.isNull(dictType)) {
            throw new BusinessException(ErrorCode.DICT_TYPE_NOT_FOUND);
        }

        // 2. 调用聚合根方法逻辑删除
        dictType.delete();

        // 3. 仓储保存 (主表逻辑删除 + 数据项级联清理)
        dictTypeRepository.save(dictType);
        log.info("字典类型已删除：id={}，dictType={}", dictType.getId(), dictType.getDictType());
    }
}
