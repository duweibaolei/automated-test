package com.dwl.dao.test_management.mapper.element;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 页面元素 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "页面元素 Mapper 接口")
@Mapper
public interface PageElementMapper extends BaseMapper<PageElement> {
}
