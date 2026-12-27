package com.dwl.common.constant.testmanagement;

import com.dwl.common.enums.CaseStatus;
import com.dwl.common.enums.ai.client.AiResultSource;

import java.util.List;
import java.util.Set;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 测试管理常量
 * <p>
 * 统一维护用例与业务链路编号前缀、变更生成用例规则、用例状态集合、生成上限与导入模板。
 *
 * @Author ByDWL
 */
public final class TestManagementConstant {

    /**
     * 测试用例编号前缀
     */
    public static final String CASE_NO_PREFIX = "TC-";
    /**
     * 业务链路编号前缀
     */
    public static final String LINK_NO_PREFIX = "BL-";
    /**
     * 变更路径拼入需求的条数上限
     */
    public static final int MAX_CHANGED_PATHS = 20;
    /**
     * 变更路径段落标题
     */
    public static final String CHANGED_PATH_HEADER = "\n\n受影响变更路径：\n- ";
    /**
     * 变更路径分隔符
     */
    public static final String CHANGED_PATH_SEPARATOR = "\n- ";
    /**
     * 页面描述前缀
     */
    public static final String PAGE_DESCRIPTION_PREFIX = "变更影响页面：";
    /**
     * CSV 导入/导出格式标识
     */
    public static final String FORMAT_CSV = "csv";
    /**
     * JSON 导入格式标识
     */
    public static final String FORMAT_JSON = "json";
    /**
     * 单次导入最大数据行数
     */
    public static final int MAX_IMPORT_ROWS = 200;
    /**
     * 导入文件中多条断言的分隔符
     */
    public static final String ASSERTION_SEPARATOR = "|";
    /**
     * UTF-8 BOM，保证 Excel 正确识别中文 CSV
     */
    public static final String UTF8_BOM = "\uFEFF";
    /**
     * CSV 换行符
     */
    public static final String CSV_LINE_SEPARATOR = "\r\n";
    /**
     * 步骤动作类型必填提示
     */
    public static final String STEP_ACTION_TYPE_REQUIRED_MESSAGE = "步骤动作类型不能为空";
    /**
     * 数据集内容必须为合法 JSON 对象提示
     */
    public static final String DATA_SET_INVALID_JSON_MESSAGE = "数据内容必须是合法的 JSON 对象";
    /**
     * 标签 ID 必填提示
     */
    public static final String TAG_ID_REQUIRED_MESSAGE = "标签 ID 不能为空";
    /**
     * 断言类型不合法提示前缀
     */
    public static final String ASSERT_TYPE_INVALID_MESSAGE_PREFIX = "断言类型不合法：";
    /**
     * 更新接口允许设置的用例状态
     */
    public static final Set<String> CASE_EDITABLE_STATUSES = Set.of(
            CaseStatus.ACTIVE.getCode(), CaseStatus.UNSTABLE.getCode(),
            CaseStatus.DISABLED.getCode(), CaseStatus.DRAFT.getCode());
    /**
     * 全部合法用例状态，供历史快照回滚校验（含 published）
     */
    public static final Set<String> CASE_KNOWN_STATUSES = Set.of(
            CaseStatus.ACTIVE.getCode(), CaseStatus.UNSTABLE.getCode(),
            CaseStatus.DISABLED.getCode(), CaseStatus.PUBLISHED.getCode(),
            CaseStatus.DRAFT.getCode());
    /**
     * 覆盖范围路径模式最大长度
     */
    public static final int SCOPE_PATH_PATTERN_MAX_LENGTH = 512;
    /**
     * 定位值最大长度
     */
    public static final int LOCATOR_MAX_VALUE_LENGTH = 512;
    /**
     * 链路节点标识最大长度
     */
    public static final int LINK_MAX_IDENTIFIER_LENGTH = 512;
    /**
     * 链路节点标识归一化时去掉的文件扩展名
     */
    public static final Set<String> LINK_FILE_EXTENSIONS = Set.of(
            "java", "kt", "ts", "tsx", "js", "jsx", "vue", "sql", "xml", "yml", "yaml",
            "properties", "py", "go", "c", "h", "cpp", "hpp", "json", "md");
    /**
     * 单次变更分析自动生成的页面目标上限
     */
    public static final int CHANGE_CASE_MAX_TARGETS_PER_ANALYSIS = 5;
    /**
     * 单个页面的自动生成用例数量上限
     */
    public static final int CHANGE_CASE_MAX_CASES_PER_TARGET = 5;
    /**
     * 变更分析自动生成用例未命中已有用例时的默认归属模块
     */
    public static final String CHANGE_CASE_DEFAULT_MODULE_NAME = "前端页面";
    /**
     * 用例归属模块名称最大长度
     */
    public static final int CHANGE_CASE_MODULE_NAME_MAX_LENGTH = 128;
    /**
     * 目标系统登录配置字典类型
     */
    public static final String DICT_TYPE_TEST_LOGIN_CONFIG = "test_login_config";
    /**
     * 目标系统测试账号字典类型
     */
    public static final String DICT_TYPE_TEST_USER = "test_user";
    /**
     * AI 用例生成默认数量
     */
    public static final int GENERATE_CASE_DEFAULT_MAX_CASES = 5;
    /**
     * AI 用例生成数量硬上限
     */
    public static final int GENERATE_CASE_HARD_MAX_CASES = 10;
    /**
     * 允许落库的 AI 生成来源
     */
    public static final Set<String> GENERATION_SOURCES = Set.of(
            AiResultSource.LLM.getCode(), AiResultSource.HEURISTIC.getCode());
    /**
     * CSV 导入固定表头
     */
    public static final List<String> IMPORT_CSV_HEADER = List.of(
            "caseName", "moduleName", "priority", "description", "steps", "assertions");
    /**
     * CSV 导入模板内容，含 UTF-8 BOM
     */
    public static final String IMPORT_CSV_TEMPLATE = UTF8_BOM
            + "caseName,moduleName,priority,description,steps,assertions\n"
            + "用户登录-正常流程,用户中心,P1,验证登录主流程,"
            + "\"[{\"\"action\"\":\"\"navigate\"\",\"\"target\"\":\"\"https://example.com/login\"\"},"
            + "{\"\"action\"\":\"\"fill\"\",\"\"target\"\":\"\"#username\"\",\"\"value\"\":\"\"admin\"\"}]\","
            + "登录成功|跳转到首页\n";
    /**
     * JSON 导入模板内容
     */
    public static final String IMPORT_JSON_TEMPLATE = """
            [
              {
                "caseName": "用户登录-正常流程",
                "moduleName": "用户中心",
                "priority": "P1",
                "description": "验证登录主流程",
                "steps": [
                  {"action": "navigate", "target": "https://example.com/login"},
                  {"action": "fill", "target": "#username", "value": "admin"}
                ],
                "assertions": ["登录成功", "跳转到首页"]
              }
            ]
            """;
    /**
     * 用例编号冲突最大尝试次数（含首次）
     */
    public static final int CASE_NO_MAX_ATTEMPTS = 3;
    /**
     * 自动生成用例失败原因最大保存长度
     */
    public static final int CHANGE_CASE_GENERATION_ERROR_MAX_LENGTH = 512;
    /**
     * 自动生成用例需求：触发场景标题
     */
    public static final String CHANGE_CASE_TRIGGER_SCENARIO_HEADER = "\n\n触发场景：";
    /**
     * 自动生成用例需求：手动补充说明标题
     */
    public static final String CHANGE_CASE_MANUAL_DESCRIPTION_HEADER = "\n手动补充说明：";
    /**
     * 自动生成用例需求：缺省触发场景
     */
    public static final String CHANGE_CASE_TRIGGER_SCENARIO_DEFAULT = "未指定触发场景";
    /**
     * 自动生成用例需求：分支、边界与异常覆盖要求
     */
    public static final String CHANGE_CASE_COVERAGE_GUIDANCE = """
            
            
            用例覆盖要求：
            - 覆盖主流程与当前触发场景对应的业务逻辑分支（成功、失败、权限或状态切换等）
            - 覆盖参数边界条件（空值、超长、特殊字符、非法格式、临界值）
            - 覆盖异常处理路径（接口失败、校验失败、无权限、重复操作等）
            - 每条用例包含必要的测试数据准备步骤、操作步骤和可验证的断言""";
    /**
     * 标签名称最大长度
     */
    public static final int TAG_NAME_MAX_LENGTH = 64;
    /**
     * 自动标签：AI 生成
     */
    public static final String TAG_AI_GENERATED_NAME = "AI生成";
    /**
     * 自动标签：AI 生成颜色
     */
    public static final String TAG_AI_GENERATED_COLOR = "紫";
    /**
     * 自动标签：变更回归
     */
    public static final String TAG_CHANGE_REGRESSION_NAME = "变更回归";
    /**
     * 自动标签：变更回归颜色
     */
    public static final String TAG_CHANGE_REGRESSION_COLOR = "蓝";
    /**
     * 自动标签：低风险
     */
    public static final String TAG_RISK_LOW_NAME = "低风险";
    /**
     * 自动标签：低风险颜色
     */
    public static final String TAG_RISK_LOW_COLOR = "绿";
    /**
     * 自动标签：中风险
     */
    public static final String TAG_RISK_MEDIUM_NAME = "中风险";
    /**
     * 自动标签：中风险颜色
     */
    public static final String TAG_RISK_MEDIUM_COLOR = "橙";
    /**
     * 自动标签：高风险
     */
    public static final String TAG_RISK_HIGH_NAME = "高风险";
    /**
     * 自动标签：高风险颜色
     */
    public static final String TAG_RISK_HIGH_COLOR = "红";
    /**
     * 自动标签：模块标签前缀
     */
    public static final String TAG_MODULE_PREFIX = "模块-";
    /**
     * 自动标签：模块标签颜色
     */
    public static final String TAG_MODULE_COLOR = "蓝";
    /**
     * 自动生成业务链路名称前缀
     */
    public static final String AUTO_LINK_NAME_PREFIX = "变更分析自动链路-";
    /**
     * 自动生成业务链路描述前缀
     */
    public static final String AUTO_LINK_DESCRIPTION_PREFIX = "由变更分析自动生成，分析ID：";
    /**
     * 自动沉淀页面元素编码前缀
     */
    public static final String AUTO_ELEMENT_CODE_PREFIX = "auto_";
    /**
     * 自动沉淀页面元素编码哈希长度
     */
    public static final int AUTO_ELEMENT_HASH_LENGTH = 16;
    /**
     * 自动沉淀页面元素兜底 data-testid 前缀
     */
    public static final String AUTO_ELEMENT_FALLBACK_TEST_ID_PREFIX = "auto-";
    /**
     * 自动沉淀页面元素兜底 data-testid 哈希长度
     */
    public static final int AUTO_ELEMENT_FALLBACK_HASH_LENGTH = 12;
    /**
     * 自动沉淀页面元素描述前缀
     */
    public static final String AUTO_ELEMENT_DESCRIPTION_PREFIX = "由 AI 生成用例自动沉淀，原始目标：";
    /**
     * 自动沉淀页面元素所属页面名称最大长度
     */
    public static final int AUTO_ELEMENT_PAGE_NAME_MAX_LENGTH = 128;
    /**
     * 自动沉淀页面元素名称最大长度
     */
    public static final int AUTO_ELEMENT_NAME_MAX_LENGTH = 128;
    /**
     * 自动沉淀页面元素描述最大长度
     */
    public static final int AUTO_ELEMENT_DESCRIPTION_MAX_LENGTH = 256;

    private TestManagementConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}