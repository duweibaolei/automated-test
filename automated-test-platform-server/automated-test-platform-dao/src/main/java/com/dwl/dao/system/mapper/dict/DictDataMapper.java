package com.dwl.dao.system.mapper.dict;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.entity.DictData;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 字典数据 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
@Schema(description = "字典数据 Mapper 接口")
public interface DictDataMapper extends BaseMapper<DictData> {
}
