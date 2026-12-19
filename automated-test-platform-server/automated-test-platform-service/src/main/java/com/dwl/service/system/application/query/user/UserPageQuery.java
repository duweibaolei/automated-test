package com.dwl.service.system.application.query.user;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 用户分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "用户分页查询")
public class UserPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户名 (模糊查询)
     */
    @Schema(description = "用户名 (模糊查询)", example = "adm")
    private String username;

    /**
     * 状态筛选：1-启用 0-禁用 null-全部
     */
    @Schema(description = "状态筛选：1-启用 0-禁用 null-全部", example = "1")
    private Integer status;
}
