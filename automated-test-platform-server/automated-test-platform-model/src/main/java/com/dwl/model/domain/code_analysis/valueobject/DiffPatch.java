package com.dwl.model.domain.code_analysis.valueobject;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Diff 补丁值对象
 * <p>
 * 补丁落库前按固定规则做一层文本脱敏，覆盖口令/令牌/授权头/连接串/私钥块：
 * 命中的值替换为 ***，保留键名与结构，便于摘要理解改动语义；
 * 规则只覆盖常见写法，无法覆盖任意自定义密钥格式，残余风险见
 * project-documentation/wiki/05-C计算引擎.md 与 02_code_analysis.sql 的补丁列说明
 *
 * @param content   脱敏后的补丁文本，空白归一为 null
 * @param truncated 是否截断
 * @Author ByDWL
 */
@Schema(description = """
        Diff 补丁值对象
        
        补丁落库前按固定规则做一层文本脱敏，覆盖口令/令牌/授权头/连接串/私钥块：命中的值替换为 ***，保留键名与结构，便于摘要理解改动语义
        """)
public record DiffPatch(
        @Schema(description = "脱敏后的补丁文本，空白归一为 null") String content,
        @Schema(description = "是否截断") boolean truncated
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 脱敏占位符
     */
    private static final String MASK = "***";

    /**
     * 授权头与 Bearer 令牌
     */
    private static final Pattern BEARER_PATTERN =
            Pattern.compile("(?i)(\\bBearer\\s+)[A-Za-z0-9._~+/=-]+");

    /**
     * 键值形态的口令与令牌，含 "Bearer 令牌" 整体写法
     */
    private static final Pattern SECRET_ASSIGNMENT_PATTERN = Pattern.compile(
            "(?i)(password|passwd|pwd|secret|token|api[_-]?key|access[_-]?key|"
                    + "client[_-]?secret|authorization)(\\s*[:=]\\s*)"
                    + "(\"[^\"]*\"|'[^']*'|Bearer\\s+[^\\s,;]+|[^\\s,;]+)");

    /**
     * URL 中的账号口令
     */
    private static final Pattern URL_CREDENTIAL_PATTERN =
            Pattern.compile("(?i)([a-z][a-z0-9+.-]*://[^\\s:/@]+:)([^\\s/@]+)(@)");

    /**
     * PEM 私钥块
     */
    private static final Pattern PRIVATE_KEY_PATTERN = Pattern.compile(
            "-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z ]*PRIVATE KEY-----");

    /**
     * 规则按顺序应用：先处理键值形态（含授权头里的 Bearer），再兜底独立的 Bearer 令牌
     */
    private static final List<Pattern> PATTERNS = List.of(
            SECRET_ASSIGNMENT_PATTERN,
            BEARER_PATTERN,
            URL_CREDENTIAL_PATTERN,
            PRIVATE_KEY_PATTERN);

    /**
     * 创建脱敏后的补丁值对象
     *
     * @param rawPatch  原始补丁，可为空
     * @param truncated 是否截断
     * @return 补丁值对象，空白补丁的文本归一为 null
     */
    public static DiffPatch of(String rawPatch, boolean truncated) {
        String masked = mask(rawPatch);
        String content = (Objects.isNull(masked) || masked.isBlank()) ? null : masked;
        return new DiffPatch(content, truncated);
    }

    /**
     * 对补丁文本做敏感信息脱敏
     *
     * @param patch 原始补丁，可为空
     * @return 脱敏后的补丁，入参为空时原样返回
     */
    private static String mask(String patch) {
        if (Objects.isNull(patch) || patch.isBlank()) {
            return patch;
        }
        String masked = PATTERNS.get(0).matcher(patch).replaceAll("$1$2" + MASK);
        masked = PATTERNS.get(1).matcher(masked).replaceAll("$1" + MASK);
        masked = PATTERNS.get(2).matcher(masked).replaceAll("$1" + MASK + "$3");
        masked = PATTERNS.get(3).matcher(masked).replaceAll("[私钥已脱敏]");
        return masked;
    }

    /**
     * 获取截断标记落库值
     *
     * @return 截断返回 1，否则返回 0
     */
    public int truncatedFlag() {
        return truncated ? 1 : 0;
    }
}
