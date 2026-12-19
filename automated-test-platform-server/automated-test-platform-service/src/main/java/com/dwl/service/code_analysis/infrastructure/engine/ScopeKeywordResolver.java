package com.dwl.service.code_analysis.infrastructure.engine;

import com.dwl.common.enums.code_analysis.CodeAnalysisScopeType;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 提交信息关键字影响范围解析
 * <p>
 * 按提交信息关键字推导影响范围草稿，供本地启发式分析与引擎分析共用；
 * 引擎返回影响范围为空或降级分析时使用同一份规则，避免两处口径分叉
 *
 * @Author ByDWL
 */
final class ScopeKeywordResolver {

    private ScopeKeywordResolver() {
    }

    /**
     * 根据提交信息关键字解析影响范围
     *
     * @param messages 提交信息列表
     * @return 影响范围草稿列表，永不为空
     */
    static List<EngineAnalysisResult.AffectedScopeDraft> resolve(List<String> messages) {
        String text = joinMessages(messages);
        List<EngineAnalysisResult.AffectedScopeDraft> scopes = new ArrayList<>();
        if (containsAny(text, "sql", "migration", "数据库", "建表")) {
            scopes.add(draft(CodeAnalysisScopeType.DATABASE_TABLE, "数据库变更", "database"));
        }
        if (containsAny(text, "api", "controller", "接口")) {
            scopes.add(draft(CodeAnalysisScopeType.BACKEND_API, "后端接口变更", "backend/api"));
        }
        if (containsAny(text, "service", "handler", "服务")) {
            scopes.add(draft(CodeAnalysisScopeType.BACKEND_SERVICE, "后端服务变更", "backend/service"));
        }
        if (containsAny(text, "vue", "view", "page", "页面")) {
            scopes.add(draft(CodeAnalysisScopeType.FRONTEND_PAGE, "前端页面变更", "frontend/page"));
        }
        if (containsAny(text, "component", "组件")) {
            scopes.add(draft(CodeAnalysisScopeType.FRONTEND_COMPONENT, "前端组件变更", "frontend/component"));
        }
        // 无关键字命中时给出默认后端服务范围，保证影响范围不为空
        if (scopes.isEmpty()) {
            scopes.add(draft(CodeAnalysisScopeType.BACKEND_SERVICE, "后端服务变更", "backend/service"));
        }
        return scopes;
    }

    /**
     * 合并提交信息为小写文本
     *
     * @param messages 提交信息列表
     * @return 合并后的文本
     */
    private static String joinMessages(List<String> messages) {
        if (Objects.isNull(messages) || messages.isEmpty()) {
            return "";
        }
        return messages.stream()
                .filter(Objects::nonNull)
                .reduce((left, right) -> left + " " + right)
                .orElse("")
                .toLowerCase(Locale.ROOT);
    }

    /**
     * 判断文本是否包含任一关键字
     *
     * @param text     文本 (小写)
     * @param keywords 关键字
     * @return 命中返回 true
     */
    private static boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 构造影响范围草稿
     *
     * @param type 范围类型
     * @param name 范围名称
     * @param path 范围路径
     * @return 影响范围草稿
     */
    private static EngineAnalysisResult.AffectedScopeDraft draft(CodeAnalysisScopeType type,
                                                                 String name,
                                                                 String path) {
        return EngineAnalysisResult.AffectedScopeDraft.builder()
                .scopeType(type.getCode())
                .scopeName(name)
                .scopePath(path)
                .build();
    }
}
