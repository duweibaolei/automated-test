package com.dwl.common.constant.code_analysis;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 变更分析常量
 * <p>
 * 统一维护影响范围来源、影响类型、风险评分规则与风险因素文案等固定值。
 *
 * @Author ByDWL
 */
@Schema(description = """
        变更分析常量
        
        统一维护影响范围来源、影响类型、风险评分规则与风险因素文案等固定值。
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
     * 风险因素编码：风险等级
     */
    public static final String RISK_FACTOR_CODE_RISK_LEVEL = "RISK_LEVEL";
    /**
     * 风险因素编码：风险等级来源
     */
    public static final String RISK_FACTOR_CODE_RISK_SOURCE = "RISK_SOURCE";
    /**
     * 风险因素编码：人工调整风险等级
     */
    public static final String RISK_FACTOR_CODE_MANUAL_ADJUSTED = "MANUAL_ADJUSTED";
    /**
     * 风险因素编码：变更规模未知
     */
    public static final String RISK_FACTOR_CODE_CHANGE_SCALE_UNKNOWN = "CHANGE_SCALE_UNKNOWN";
    /**
     * 风险因素编码：变更规模
     */
    public static final String RISK_FACTOR_CODE_CHANGE_SCALE = "CHANGE_SCALE";
    /**
     * 风险因素编码：代码改动量
     */
    public static final String RISK_FACTOR_CODE_CODE_CHURN = "CODE_CHURN";
    /**
     * 风险因素编码：影响范围
     */
    public static final String RISK_FACTOR_CODE_AFFECTED_SCOPE = "AFFECTED_SCOPE";
    /**
     * 风险因素编码：受影响用例
     */
    public static final String RISK_FACTOR_CODE_AFFECTED_CASE = "AFFECTED_CASE";
    /**
     * 风险因素名称：风险等级
     */
    public static final String RISK_FACTOR_NAME_RISK_LEVEL = "风险等级";
    /**
     * 风险因素名称：风险等级来源
     */
    public static final String RISK_FACTOR_NAME_RISK_SOURCE = "风险等级来源";
    /**
     * 风险因素名称：人工调整风险等级
     */
    public static final String RISK_FACTOR_NAME_MANUAL_ADJUSTED = "人工调整风险等级";
    /**
     * 风险因素名称：变更规模未知
     */
    public static final String RISK_FACTOR_NAME_CHANGE_SCALE_UNKNOWN = "变更规模未知";
    /**
     * 风险因素名称：变更规模
     */
    public static final String RISK_FACTOR_NAME_CHANGE_SCALE = "变更规模";
    /**
     * 风险因素名称：代码改动量
     */
    public static final String RISK_FACTOR_NAME_CODE_CHURN = "代码改动量";
    /**
     * 风险因素名称：影响范围
     */
    public static final String RISK_FACTOR_NAME_AFFECTED_SCOPE = "影响范围";
    /**
     * 风险因素名称：受影响用例
     */
    public static final String RISK_FACTOR_NAME_AFFECTED_CASE = "受影响用例";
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
    public static final String RISK_FACTOR_DESC_CODE_CHURN_ADDED_PREFIX = "+";
    /**
     * 风险因素说明：代码改动量删除前缀
     */
    public static final String RISK_FACTOR_DESC_CODE_CHURN_DELETED_PREFIX = "/-";
    /**
     * 风险因素说明：代码改动量后缀
     */
    public static final String RISK_FACTOR_DESC_CODE_CHURN_SUFFIX = " 行";
    /**
     * 风险因素说明：影响范围数量后缀
     */
    public static final String RISK_FACTOR_DESC_AFFECTED_SCOPE_SUFFIX = " 个影响范围";
    /**
     * 风险因素说明：受影响用例数量后缀
     */
    public static final String RISK_FACTOR_DESC_AFFECTED_CASE_SUFFIX = " 条用例";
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
