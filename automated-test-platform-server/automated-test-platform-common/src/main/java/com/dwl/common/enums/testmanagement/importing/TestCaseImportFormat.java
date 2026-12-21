package com.dwl.common.enums.testmanagement.importing;

import com.dwl.common.constant.testmanagement.TestManagementConstant;
import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 测试用例导入格式枚举
 * <p>
 * 统一维护测试用例批量导入支持的格式标识与业务含义。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        测试用例导入格式枚举
        
        统一维护测试用例批量导入支持的格式标识与业务含义。
        """)
public enum TestCaseImportFormat implements CodedEnum {

    /**
     * CSV 导入格式
     */
    CSV(TestManagementConstant.FORMAT_CSV, "CSV 格式"),
    /**
     * JSON 导入格式
     */
    JSON(TestManagementConstant.FORMAT_JSON, "JSON 格式");

    /**
     * 格式编码
     */
    @Schema(description = "格式编码")
    private final String code;

    /**
     * 格式描述
     */
    @Schema(description = "格式描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 格式编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static TestCaseImportFormat fromCode(String code) {
        return CodedEnum.fromCode(TestCaseImportFormat.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 格式编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(TestCaseImportFormat.class, code);
    }
}