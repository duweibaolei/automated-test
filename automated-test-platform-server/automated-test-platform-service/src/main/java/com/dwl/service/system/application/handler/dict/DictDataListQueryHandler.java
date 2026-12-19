package com.dwl.service.system.application.handler.dict;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.system.mapper.dict.DictDataMapper;
import com.dwl.dao.system.mapper.dict.DictTypeMapper;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.entity.DictData;
import com.dwl.service.system.application.query.dict.DictDataListQuery;
import com.dwl.service.system.application.vo.dict.DictDataVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 字典数据列表查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
 *
 * @Author ByDWL
 */
@Schema(description = """
        字典数据列表查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DictDataListQueryHandler {

    private final DictTypeMapper dictTypeMapper;
    private final DictDataMapper dictDataMapper;

    /**
     * 处理字典数据列表查询
     *
     * @param query 字典数据列表查询
     * @return 字典数据列表
     */
    public List<DictDataVO> handle(DictDataListQuery query) {
        // 1. 校验字典类型存在
        LambdaQueryWrapper<DictType> typeWrapper = new LambdaQueryWrapper<DictType>()
                .eq(DictType::getDictType, query.getDictType());
        DictType dictType = dictTypeMapper.selectOne(typeWrapper);
        if (Objects.isNull(dictType)) {
            throw new BusinessException(ErrorCode.DICT_TYPE_NOT_FOUND);
        }

        // 2. 查询该类型下的全部数据项 (按排序升序)
        LambdaQueryWrapper<DictData> wrapper = new LambdaQueryWrapper<DictData>()
                .eq(DictData::getDictType, query.getDictType())
                .orderByAsc(DictData::getSortOrder);
        List<DictData> dataList = dictDataMapper.selectList(wrapper);

        // 3. 组装 VO
        return dataList.stream().map(DictDataVO::from).collect(Collectors.toList());
    }
}
