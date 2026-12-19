package com.dwl.common.constant.testmanagement;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 测试管理常量
 * <p>
 * 统一维护用例与业务链路编号前缀、变更生成用例的路径拼接规则。
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试管理常量
        
        统一维护用例与业务链路编号前缀、变更生成用例的路径拼接规则。
        """)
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

    private TestManagementConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
