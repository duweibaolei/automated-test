package com.dwl.common.constant.code_analysis;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 变更分析常量
 * <p>
 * 统一维护影响范围来源、影响类型和回归圈选使用的固定编码。
 *
 * @Author ByDWL
 */
@Schema(description = """
        变更分析常量
        
        统一维护影响范围来源、影响类型和回归圈选使用的固定编码。
        """)
public final class CodeAnalysisConstant {

    /**
     * 条目来源：自动分析
     */
    public static final String SELECTION_SOURCE_AUTO = "auto";
    /**
     * 条目来源：人工新增或覆盖
     */
    public static final String SELECTION_SOURCE_MANUAL = "manual";
    /**
     * 人工新增条目的影响类型
     */
    public static final String IMPACT_KIND_MANUAL_ADDED = "manual_added";
    /**
     * 变更文件
     */
    public static final String IMPACT_KIND_CHANGED_FILE = "changed_file";
    /**
     * 直接依赖方
     */
    public static final String IMPACT_KIND_DIRECT_DEPENDENT = "direct_dependent";
    /**
     * 传递依赖方
     */
    public static final String IMPACT_KIND_TRANSITIVE_DEPENDENT = "transitive_dependent";
    /**
     * 声明符号
     */
    public static final String IMPACT_KIND_SYMBOL = "symbol";
    /**
     * 改动命中的符号
     */
    public static final String IMPACT_KIND_CHANGED_SYMBOL = "changed_symbol";
    /**
     * 未知影响类型
     */
    public static final String IMPACT_KIND_UNKNOWN = "unknown";

    /**
     * 影响关系图节点上限，超出后截断并标记 truncated
     */
    public static final int IMPACT_GRAPH_MAX_NODES = 200;

    /**
     * 影响关系图边上限，超出后截断并标记 truncated
     */
    public static final int IMPACT_GRAPH_MAX_EDGES = 1000;
    /**
     * 风险等级不合法提示前缀
     */
    public static final String INVALID_RISK_LEVEL_MESSAGE_PREFIX = "风险等级不合法：";
    /**
     * 分析 ID 必填提示
     */
    public static final String ANALYSIS_ID_REQUIRED_MESSAGE = "分析 ID 不能为空";
    /**
     * 缺少变更文件路径未调用 AI 摘要日志
     */
    public static final String CHANGE_SUMMARY_MISSING_PATHS_LOG = "缺少变更文件路径，未调用 AI 摘要";
    /**
     * AI 服务未返回有效摘要日志
     */
    public static final String CHANGE_SUMMARY_EMPTY_AI_RESULT_LOG = "AI 服务未返回有效摘要";
    /**
     * 仓库认证方式不合法提示
     */
    public static final String INVALID_AUTH_TYPE_MESSAGE = "认证方式不合法";
    /**
     * 提交时间格式
     */
    public static final String COMMIT_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    /**
     * 未知作者名称
     */
    public static final String UNKNOWN_AUTHOR_NAME = "unknown";
    /**
     * 查询仓库分支列表日志模板
     */
    public static final String QUERY_REPO_BRANCHES_LOG = "查询仓库分支列表：repoId={}";

    private CodeAnalysisConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
