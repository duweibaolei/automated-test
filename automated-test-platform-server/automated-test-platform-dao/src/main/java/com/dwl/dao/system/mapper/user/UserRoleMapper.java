package com.dwl.dao.system.mapper.user;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.entity.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户角色关联 Mapper 接口
 * <p>
 * 关联表采用先物理删除后插入的同步方式，
 * 逻辑删除会导致 is_delete=1 旧行堆积且可能撞唯一键。
 *
 * @Author ByDWL
 */
@Schema(description = """
        用户角色关联 Mapper 接口
        
        关联表采用先物理删除后插入的同步方式，
        逻辑删除会导致 is_delete=1 旧行堆积且可能撞唯一键。
        """)
@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {

    /**
     * 物理删除用户的全部角色关联
     *
     * @param userId 用户 ID
     */
    @Delete("""
        DELETE FROM sys_user_role
        WHERE USER_ID = #{userId}
        """)
    void deleteByUserIdPhysically(@Param("userId") Long userId);
}
