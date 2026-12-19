package com.dwl.model.domain.system.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 用户角色关联实体
 * <p>
 * User 聚合根内的实体，表示用户与角色的多对多关联，
 * 外部不能直接操作此实体，必须通过 User 聚合根的方法。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_user_role")
@Schema(description = """
        用户角色关联实体
        
        User 聚合根内的实体，表示用户与角色的多对多关联，
        外部不能直接操作此实体，必须通过 User 聚合根的方法。
        """)
public class UserRole extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户 ID
     */
    @Schema(description = "用户 ID",
            example = "1")
    private Long userId;

    /**
     * 角色 ID
     */
    @Schema(description = "角色 ID",
            example = "1")
    private Long roleId;

    /**
     * 工厂方法：创建用户角色关联
     *
     * @param userId 用户 ID
     * @param roleId 角色 ID
     * @return 用户角色关联
     */
    public static UserRole create(Long userId, Long roleId) {
        return UserRole.builder()
                .userId(userId)
                .roleId(roleId)
                .build();
    }

}
