package com.dwl.model.domain.system.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusEntity;
import com.dwl.common.enums.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 字典数据实体
 * <p>
 * DictType 聚合根内的实体，表示字典类型下的具体键值对的数据项，
 * 外部不能直接操作此实体，必须通过 DictType 聚合根的方法。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_dict_data")
@Schema(description = """
        字典数据实体
        
        DictType 聚合根内的实体，表示字典类型下的具体键值对的数据项，
        外部不能直接操作此实体，必须通过 DictType 聚合根的方法。
        """)
public class DictData extends StatusEntity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 所属字典类型编码
     */
    @Schema(description = "所属字典类型编码",
            example = "trigger_source")
    private String dictType;

    /**
     * 字典标签
     */
    @Schema(description = "字典标签",
            example = "手动触发")
    private String dictLabel;

    /**
     * 字典值
     */
    @Schema(description = "字典值",
            example = "manual")
    private String dictValue;

    /**
     * 排序
     */
    @Schema(description = "排序",
            example = "1")
    private Integer sortOrder;

    /**
     * 样式属性
     */
    @Schema(description = "样式属性",
            example = "tag-blue")
    private String cssClass;

    /**
     * 描述
     */
    @Schema(description = "描述",
            example = "手动触发测试任务")
    private String description;

    /**
     * 创建人 ID
     */
    @Schema(description = "创建人 ID",
            example = "1")
    private Long createdBy;

    /**
     * 工厂方法：创建字典数据项
     *
     * @param dictType  字典类型编码
     * @param dictLabel 字典标签
     * @param dictValue 字典值
     * @param sortOrder 排序
     * @param cssClass  样式属性
     * @param createdBy 创建人
     * @return 新字典数据项
     */
    public static DictData create(String dictType, String dictLabel, String dictValue,
                                  Integer sortOrder, String cssClass, Long createdBy) {
        return DictData.builder()
                .dictType(dictType)
                .dictLabel(dictLabel)
                .dictValue(dictValue)
                .sortOrder(sortOrder)
                .cssClass(cssClass)
                .createdBy(createdBy)
                .status(EnableStatus.ENABLED.getValue())
                .build();
    }

}
