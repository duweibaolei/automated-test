package com.dwl.service.system.application.vo.auth;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 令牌响应 VO
 * <p>
 * 用于令牌刷新等场景，返回新生成的令牌及其元信息。
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        令牌响应 VO
        
        用于令牌刷新等场景，返回新生成的令牌及其元信息。
        """)
public class TokenVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 访问令牌
     */
    @Schema(description = "访问令牌")
    private String token;

    /**
     * 令牌类型
     */
    @Schema(description = "令牌类型",
            example = "Bearer")
    private String tokenType;

    /**
     * 过期时间（秒）
     */
    @Schema(description = "过期时间（秒）",
            example = "28800")
    private Long expiresIn;
}
