package com.dwl.service.system.application.vo.user;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.system.aggregate.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.util.List;

/**
 * 用户视图对象
 *
 * @Author ByDWL
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@DynamicFieldSource(value = User.class, includeSuperclass = false,
        exclude = {"password", "roles"})
@Schema(description = "用户视图对象")
public class UserVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 角色 ID 列表
     */
    @Schema(description = "角色 ID 列表")
    private List<Long> roleIds;

    /**
     * 角色名称列表
     */
    @Schema(description = "角色名称列表")
    private List<String> roleNames;

    /**
     * 用户聚合根转 VO
     *
     * @param user 用户聚合根
     * @return 用户 VO
     */
    public static UserVO from(User user) {
        return BeanCopyUtils.copy(user, UserVO.class);
    }
}
