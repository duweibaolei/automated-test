package com.dwl.dao.system.mapper.permission;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.Permission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {
}