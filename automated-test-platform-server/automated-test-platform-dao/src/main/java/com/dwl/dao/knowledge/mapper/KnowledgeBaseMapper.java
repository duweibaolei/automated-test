package com.dwl.dao.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeBase;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知识库 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "知识库 Mapper 接口")
@Mapper
public interface KnowledgeBaseMapper extends BaseMapper<KnowledgeBase> {
}
