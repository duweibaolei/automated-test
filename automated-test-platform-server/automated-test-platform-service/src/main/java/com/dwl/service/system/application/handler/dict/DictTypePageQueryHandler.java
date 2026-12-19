package com.dwl.service.system.application.handler.dict;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.system.mapper.dict.DictTypeMapper;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.service.system.application.query.dict.DictTypePageQuery;
import com.dwl.service.system.application.vo.dict.DictTypeVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 字典类型分页查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
 *
 * @Author ByDWL
 */
@Schema(description = """
        字典类型分页查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DictTypePageQueryHandler {

    private final DictTypeMapper dictTypeMapper;

    /**
     * 处理字典类型分页查询
     *
     * @param query 字典类型分页查询
     * @return 分页字典类型列表
     */
    public PageResult<DictTypeVO> handle(DictTypePageQuery query) {
        LambdaQueryWrapper<DictType> wrapper = new LambdaQueryWrapper<DictType>()
                .like(StringUtils.isNotNull(query.getDictType()), DictType::getDictType, query.getDictType())
                .like(StringUtils.isNotNull(query.getDictName()), DictType::getDictName, query.getDictName())
                .eq(Objects.nonNull(query.getStatus()), DictType::getStatus, query.getStatus())
                .orderByDesc(DictType::getCreatedAt);

        return PageQueryExecutor.execute(dictTypeMapper, query, wrapper, DictTypeVO::from);
    }
}
