package com.dwl.dao.test_management.mapper.link;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.entity.LinkNode;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 链路节点 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "链路节点 Mapper 接口")
@Mapper
public interface LinkNodeMapper extends BaseMapper<LinkNode> {
}
