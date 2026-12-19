package com.dwl.dao.system.mapper.permission;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.Permission;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "权限配置 Mapper 接口")
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {
}
