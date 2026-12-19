package com.dwl.service.system.application.handler.dict;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.system.mapper.dict.DictDataMapper;
import com.dwl.dao.system.mapper.dict.DictTypeMapper;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.entity.DictData;
import com.dwl.service.system.application.query.dict.DictTypeDetailQuery;
import com.dwl.service.system.application.vo.dict.DictDataVO;
import com.dwl.service.system.application.vo.dict.DictTypeVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 字典类型详情查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
 *
 * @Author ByDWL
 */
@Schema(description = """
        字典类型详情查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DictTypeDetailQueryHandler {

    private final DictTypeMapper dictTypeMapper;
    private final DictDataMapper dictDataMapper;

    /**
     * 处理字典类型详情查询 (含数据项列表)
     *
     * @param query 字典类型详情查询
     * @return 字典类型详情 VO
     */
    public DictTypeVO handle(DictTypeDetailQuery query) {
        // 1. 查询字典类型
        DictType dictType = dictTypeMapper.selectById(query.getDictTypeId());
        if (Objects.isNull(dictType)) {
            throw new BusinessException(ErrorCode.DICT_TYPE_NOT_FOUND);
        }

        // 2. 查询该类型下的数据项 (按排序升序)
        LambdaQueryWrapper<DictData> wrapper = new LambdaQueryWrapper<DictData>()
                .eq(DictData::getDictType, dictType.getDictType())
                .orderByAsc(DictData::getSortOrder);
        List<DictData> dataList = dictDataMapper.selectList(wrapper);

        // 3. 组装 VO
        DictTypeVO vo = DictTypeVO.from(dictType);
        vo.setDataList(dataList.stream().map(DictDataVO::from).collect(Collectors.toList()));
        return vo;
    }
}
