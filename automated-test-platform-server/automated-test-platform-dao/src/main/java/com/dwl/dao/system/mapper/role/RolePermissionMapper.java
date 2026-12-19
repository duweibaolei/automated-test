package com.dwl.dao.system.mapper.role;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.system.entity.RolePermission;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 角色权限关联 Mapper 接口
 * <p>
 * 关联表采用先物理删除后插入的同步方式，
 * 逻辑删除会导致 is_delete=1 旧行堆积且可能撞唯一键。
 *
 * @Author ByDWL
 */
@Schema(description = """
        角色权限关联 Mapper 接口
        
        关联表采用先物理删除后插入的同步方式，
        逻辑删除会导致 is_delete=1 旧行堆积且可能撞唯一键。
        """)
@Mapper
public interface RolePermissionMapper extends BaseMapper<RolePermission> {

    /**
     * 物理删除角色的全部权限关联
     *
     * @param roleId 角色 ID
     */
    @Delete("""
        DELETE FROM sys_role_permission
        WHERE ROLE_ID = #{roleId}
        """)
    void deleteByRoleIdPhysically(@Param("roleId") Long roleId);
}
