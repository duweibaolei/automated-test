package com.dwl.dao.system.mapper.dict;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.DictType;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 字典类型 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "字典类型 Mapper 接口")
@Mapper
public interface DictTypeMapper extends BaseMapper<DictType> {
}
