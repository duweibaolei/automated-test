package com.dwl.service.system.application.command.user;


import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.*;

/**
 * 更新用户命令
 * <p>
 * 部分更新语义：仅更新非空字段（真实姓名/邮箱/头像/状态），用户名/密码各有独立命令
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = User.class, includeSuperclass = true,
        exclude = {"username", "password", "lastLoginTime", "roles",
                FIELD_ID, FIELD_CREATED_AT, FIELD_UPDATED_AT, FIELD_IS_DELETE})
@Schema(description = """
        更新用户命令
        
        部分更新语义：仅更新非空字段（真实姓名/邮箱/头像/状态），用户名/密码各有独立命令
        """)
public class UpdateUserCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户 ID
     */
    @NotNull(message = "用户 ID 不能为空")
    @Schema(description = "用户 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long userId;
}
