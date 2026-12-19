package com.dwl.service.test_management.application.dto;

import com.dwl.service.test_management.application.port.dto.AiGeneratedStep;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 用例导入解析行
 * <p>
 * 承载单行解析结果与行级校验错误，与数据库冲突分类无关
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        用例导入解析行
        
        承载单行解析结果与行级校验错误，与数据库冲突分类无关
        """)
public class TestCaseImportRow implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 行号，CSV 为物理行号，JSON 为数组下标加一
     *
     */
    private int rowNo;

    /**
     * 用例名称
     *
     */
    private String caseName;

    /**
     * 所属模块
     *
     */
    private String moduleName;

    /**
     * 优先级
     */
    private String priority;

    /**
     * 用例描述
     *
     */
    private String description;

    /**
     * 步骤列表
     *
     */
    @Builder.Default
    private List<AiGeneratedStep> steps = new ArrayList<>();

    /**
     * 断言列表
     *
     */
    @Builder.Default
    private List<String> assertions = new ArrayList<>();

    /**
     * 行级校验错误
     *
     */
    @Builder.Default
    private List<String> errors = new ArrayList<>();

    /**
     * 是否通过行级校验
     *
     * @return 无错误返回 true
     */
    public boolean isValid() {
        return errors.isEmpty();
    }

    /**
     * 追加一条行级错误
     *
     * @param error 错误信息
     */
    public void addError(String error) {
        this.errors.add(error);
    }
}
