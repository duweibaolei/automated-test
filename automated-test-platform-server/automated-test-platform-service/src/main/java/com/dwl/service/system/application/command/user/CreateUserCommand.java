package com.dwl.service.system.application.command.user;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.List;

/**
 * 创建用户命令
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = User.class, includeSuperclass = false,
        exclude = {"avatar", "lastLoginTime", "roles"})
@Schema(description = "创建用户命令")
public class CreateUserCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 初始角色 ID 列表
     */
    @Schema(description = "初始角色 ID 列表")
    private List<Long> roleIds;
}
