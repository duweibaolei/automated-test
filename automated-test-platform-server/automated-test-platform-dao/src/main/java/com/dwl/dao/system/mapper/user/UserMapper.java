package com.dwl.dao.system.mapper.user;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.aggregate.User;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户配置 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "用户配置 Mapper 接口")
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
