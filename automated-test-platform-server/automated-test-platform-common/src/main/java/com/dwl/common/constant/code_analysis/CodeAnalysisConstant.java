package com.dwl.common.constant.code_analysis;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 变更分析常量
 * <p>
 * 统一维护影响关系图阈值、风险评分规则、风险因素文案、补丁脱敏规则与引擎降级提示等固定值。
 *
 * @Author ByDWL
 */
public final class CodeAnalysisConstant {

    /**
     * 影响关系图节点上限，超出后截断并标记 truncated
     */
    public static final int IMPACT_GRAPH_MAX_NODES = 200;

    /**
     * 影响关系图边上限，超出后截断并标记 truncated
     */
    public static final int IMPACT_GRAPH_MAX_EDGES = 1000;
    /**
     * 风险分数上限
     */
    public static final int RISK_MAX_SCORE = 100;
    /**
     * 高风险等级基础分
     */
    public static final int RISK_HIGH_BASE_SCORE = 50;
    /**
     * 中风险等级基础分
     */
    public static final int RISK_MEDIUM_BASE_SCORE = 30;
    /**
     * 低风险等级基础分
     */
    public static final int RISK_LOW_BASE_SCORE = 10;
    /**
     * 变更规模分上限
     */
    public static final int RISK_MAX_SCALE_SCORE = 20;
    /**
     * 代码改动量分上限
     */
    public static final int RISK_MAX_CHURN_SCORE = 10;
    /**
     * 影响范围分上限
     */
    public static final int RISK_MAX_SCOPE_SCORE = 10;
    /**
     * 受影响用例分上限
     */
    public static final int RISK_MAX_CASE_SCORE = 10;
    /**
     * 每个变更文件计分
     */
    public static final int RISK_SCORE_PER_CHANGED_FILE = 2;
    /**
     * 每累计多少变更行计一分
     */
    public static final int RISK_CHURN_PER_SCORE = 100;
    /**
     * 每个影响范围计分
     */
    public static final int RISK_SCORE_PER_SCOPE = 2;

    /**
     * 风险因素说明：生效风险等级前缀
     */
    public static final String RISK_FACTOR_DESC_RISK_LEVEL_PREFIX = "生效风险等级：";
    /**
     * 风险因素说明：风险等级来源前缀
     */
    public static final String RISK_FACTOR_DESC_RISK_SOURCE_PREFIX = "风险等级来源：";
    /**
     * 风险因素说明：人工调整风险等级前缀
     */
    public static final String RISK_FACTOR_DESC_MANUAL_ADJUSTED_PREFIX = "人工调整为：";
    /**
     * 风险因素说明：人工调整原因前缀
     */
    public static final String RISK_FACTOR_DESC_MANUAL_ADJUST_REASON_PREFIX = "; 原因：";
    /**
     * 风险因素说明：变更规模未知
     */
    public static final String RISK_FACTOR_DESC_CHANGE_SCALE_UNKNOWN = "未能获取真实 diff 统计，规模分按 0 计";
    /**
     * 风险因素说明：变更文件数后缀
     */
    public static final String RISK_FACTOR_DESC_CHANGE_SCALE_SUFFIX = " 个文件";
    /**
     * 风险因素说明：代码改动量新增前缀
     */
    public static final String RISK_FACTOR_DESC_CHURN_ADDED_PREFIX = "+";
    /**
     * 风险因素说明：代码改动量删除前缀
     */
    public static final String RISK_FACTOR_DESC_CHURN_DELETED_PREFIX = "/-";
    /**
     * 风险因素说明：代码改动量后缀
     */
    public static final String RISK_FACTOR_DESC_CHURN_SUFFIX = " 行";
    /**
     * 风险因素说明：影响范围数量后缀
     */
    public static final String RISK_FACTOR_DESC_AFFECTED_SCOPE_SUFFIX = " 个影响范围";
    /**
     * 风险因素说明：受影响用例数量后缀
     */
    public static final String RISK_FACTOR_DESC_AFFECTED_CASE_SUFFIX = " 条用例";
    /**
     * 引擎变更文件依据前缀，依据文本中紧跟源码路径
     */
    public static final String ENGINE_EVIDENCE_CHANGED_FILE_PREFIX = "变更文件：";
    /**
     * 影响关系图文件节点类型
     */
    public static final String IMPACT_GRAPH_NODE_TYPE_FILE = "file";
    /**
     * 影响关系图文件节点 ID 前缀
     */
    public static final String IMPACT_GRAPH_FILE_NODE_ID_PREFIX = "file:";
    /**
     * 影响关系图范围节点 ID 前缀
     */
    public static final String IMPACT_GRAPH_SCOPE_NODE_ID_PREFIX = "scope:";
    /**
     * 高风险变更行数阈值
     */
    public static final int RISK_HIGH_CHANGED_LINES = 300;
    /**
     * 高风险变更文件数阈值
     */
    public static final int RISK_HIGH_CHANGED_FILES = 10;
    /**
     * 中风险变更行数阈值
     */
    public static final int RISK_MEDIUM_CHANGED_LINES = 100;
    /**
     * 中风险变更文件数阈值
     */
    public static final int RISK_MEDIUM_CHANGED_FILES = 5;
    /**
     * 补丁脱敏占位符
     */
    public static final String DIFF_PATCH_MASK = "***";
    /**
     * 补丁脱敏正则：授权头与 Bearer 令牌
     */
    public static final String DIFF_PATCH_BEARER_REGEX = "(?i)(\\bBearer\\s+)[A-Za-z0-9._~+/=-]+";
    /**
     * 补丁脱敏正则：键值形态的口令与令牌
     */
    public static final String DIFF_PATCH_SECRET_ASSIGNMENT_REGEX =
            "(?i)(password|passwd|pwd|secret|token|api[_-]?key|access[_-]?key|"
                    + "client[_-]?secret|authorization)(\\s*[:=]\\s*)"
                    + "(\"[^\"]*\"|'[^']*'|Bearer\\s+[^\\s,;]+|[^\\s,;]+)";
    /**
     * 补丁脱敏正则：URL 中的账号口令
     */
    public static final String DIFF_PATCH_URL_CREDENTIAL_REGEX =
            "(?i)([a-z][a-z0-9+.-]*://[^\\s:/@]+:)([^\\s/@]+)(@)";
    /**
     * 补丁脱敏正则：PEM 私钥块
     */
    public static final String DIFF_PATCH_PRIVATE_KEY_REGEX =
            "-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z ]*PRIVATE KEY-----";
    /**
     * 统计查询生效风险等级表达式
     */
    public static final String STATISTICS_EFFECTIVE_RISK_EXPRESSION =
            "CASE WHEN risk_level_manual IS NOT NULL AND risk_level_manual <> '' "
                    + "THEN risk_level_manual ELSE risk_level END";
    /**
     * 统计查询分组计数别名
     */
    public static final String STATISTICS_COUNT_ALIAS = "COUNT(*) AS cnt";
    /**
     * 统计查询生效风险等级分组列别名
     */
    public static final String STATISTICS_EFFECTIVE_RISK_ALIAS = "effective_risk";
    /**
     * 统计查询分组计数结果键
     */
    public static final String STATISTICS_COUNT_KEY = "cnt";
    /**
     * 变更摘要不可用原因最大长度
     */
    public static final int SUMMARY_MAX_REASON_LENGTH = 500;
    /**
     * 变更摘要补丁入参最大长度
     */
    public static final int SUMMARY_MAX_DIFF_CONTENT_LENGTH = 8000;
    /**
     * 变更摘要测试建议分隔符
     */
    public static final String SUMMARY_SUGGESTION_SEPARATOR = "\n";
    /**
     * 变更摘要生成中状态超时回收时长（分钟）
     */
    public static final long SUMMARY_GENERATING_RECLAIM_MINUTES = 10L;
    /**
     * 变更分析失败原因最大长度
     */
    public static final int ANALYSIS_FAILURE_REASON_MAX_LENGTH = 512;
    /**
     * 分析编号冲突最大尝试次数（含首次）
     */
    public static final int ANALYSIS_NO_MAX_ATTEMPTS = 3;
    /**
     * 裸仓库目录前缀
     */
    public static final String GIT_BARE_REPO_PREFIX = "poll-repo-";
    /**
     * 私钥 PEM 头部标识
     */
    public static final String GIT_PRIVATE_KEY_MARKER = "PRIVATE KEY";
    /**
     * Webhook 签名 HMAC 算法
     */
    public static final String GIT_WEBHOOK_HMAC_SHA256 = "HmacSHA256";
    /**
     * Webhook 签名前缀
     */
    public static final String GIT_WEBHOOK_SIGNATURE_PREFIX = "sha256=";
    /**
     * 引擎调用失败的降级摘要后缀
     */
    public static final String ENGINE_DEGRADED_SUMMARY_SUFFIX = " [引擎调用失败，已降级为本地启发式分析]";
    /**
     * 引擎未实现影响分析的降级摘要后缀
     */
    public static final String ENGINE_UNIMPLEMENTED_SUMMARY_SUFFIX =
            " [引擎未实现影响分析，已降级为本地启发式分析]";
    /**
     * 引擎未实现影响分析原因
     */
    public static final String ENGINE_UNIMPLEMENTED_REASON = "引擎未实现影响分析";
    /**
     * 引擎调用失败原因
     */
    public static final String ENGINE_CALL_FAILED_REASON = "引擎调用失败";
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