package com.dwl.security.jwt;


import com.dwl.common.util.StringUtils;
import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;
import static com.dwl.common.constant.system.SecurityConstant.BEARER_PREFIX;

/**
 * Bearer 令牌解析工具
 * <p>
 * 统一 Authorization 头中 Bearer 前缀的常量与截取规则，全局应以此处为准。
 *
 * @Author ByDWL
 */
@Schema(description = """
        Bearer 令牌解析工具
        
        统一 Authorization 头中 Bearer 前缀的常量与截取规则，全局应以此处为准。
        """)
public final class BearerTokenResolver {

    /**
     * 私有构造函数，防止实例化
     */
    private BearerTokenResolver() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 去除 Bearer 前缀
     *
     * @param header Authorization 头原始值
     * @return 去除前缀后的令牌
     */
    public static String resolve(String header) {
        if (StringUtils.isNullOrEmpty(header)) {
            return "";
        }
        return header.startsWith(BEARER_PREFIX) ? header.substring(BEARER_PREFIX.length()) : header;
    }
}
