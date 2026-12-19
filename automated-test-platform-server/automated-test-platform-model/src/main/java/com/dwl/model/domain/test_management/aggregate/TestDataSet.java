package com.dwl.model.domain.test_management.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.SourceType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 测试数据集聚合根
 * <p>
 * 测试管理域的聚合根，管理参数化测试数据集。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("test_data_set")
@Schema(description = """
        测试数据集聚合根
        
        测试管理域的聚合根，管理参数化测试数据集。
        """)
public class TestDataSet extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 数据集名称
     */
    @Schema(description = "数据集名称",
            example = "用户登录测试数据")
    private String setName;

    /**
     * 数据集描述
     */
    @Schema(description = "数据集描述")
    private String description;

    /**
     * 数据内容（JSON 格式）
     */
    @Schema(description = "数据内容（JSON 格式）")
    private String dataJson;

    /**
     * 来源：auto-自动生成，manual-人工录入
     */
    @Schema(description = "来源：auto-自动生成，manual-人工录入",
            example = "manual",
            implementation = SourceType.class)
    private String source;

    /**
     * 创建人 ID
     */
    @Schema(description = "创建人 ID")
    private Long createdBy;

    /**
     * 更新时间
     */

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建测试数据集
     *
     * @param setName     数据集名称
     * @param description 描述
     * @param dataJson    数据内容
     * @param source      来源
     * @param createdBy   创建人 ID
     * @return 新测试数据集
     */
    public static TestDataSet create(String setName, String description, String dataJson,
                                     String source, Long createdBy) {
        return TestDataSet.builder()
                .setName(setName).description(description).dataJson(dataJson)
                .source(source).createdBy(createdBy).build();
    }

    /**
     * 更新数据集基本信息
     *
     * @param setName     数据集名称
     * @param description 描述
     * @param source      来源
     */
    public void updateInfo(String setName, String description, String source) {
        this.setName = setName;
        this.description = description;
        this.source = source;
    }

    /**
     * 更新数据内容
     *
     * @param dataJson 数据内容
     */
    public void updateData(String dataJson) {
        this.dataJson = dataJson;
    }

}
