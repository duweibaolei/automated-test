package com.dwl.dao.system.mapper.role;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.Role;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {
}