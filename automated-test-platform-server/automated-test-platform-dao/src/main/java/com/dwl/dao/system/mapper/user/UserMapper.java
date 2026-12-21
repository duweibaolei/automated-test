package com.dwl.dao.system.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}