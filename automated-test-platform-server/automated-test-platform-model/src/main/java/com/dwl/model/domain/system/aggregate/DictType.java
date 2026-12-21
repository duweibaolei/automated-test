package com.dwl.model.domain.system.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.EnableStatus;
import com.dwl.model.domain.system.entity.DictData;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 字典类型聚合根
 * <p>
 * 系统管理域的聚合根，封装字典类型的业务规则，
 * 一个字典类型包含多个字典数据项DictData，字典数据是聚合内实体。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_dict_type")
@Schema(description = """
        字典类型聚合根
        
        系统管理域的聚合根，封装字典类型的业务规则，
        一个字典类型包含多个字典数据项DictData，字典数据是聚合内实体。
        """)
public class DictType extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 字典类型编码
     */
    @Schema(description = "字典类型编码",
            example = "trigger_source")
    private String dictType;

    /**
     * 字典类型名称
     */
    @Schema(description = "字典类型名称",
            example = "触发来源")
    private String dictName;

    /**
     * 描述
     */
    @Schema(description = "描述",
            example = "测试任务触发来源字典")
    private String description;

    /**
     * 创建人 ID
     */
    @Schema(description = "创建人 ID",
            example = "1")
    private Long createdBy;

    /**
     * 字典数据项列表
     */
    @Schema(description = "字典数据项列表")
    @Builder.Default
    private transient List<DictData> dictDataList = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建字典类型
     *
     * @param dictType    字典类型编码
     * @param dictName    字典类型名称
     * @param description 描述
     * @param createdBy   创建人 ID
     * @return 新字典类型
     */
    public static DictType create(String dictType, String dictName, String description,
                                  Long createdBy) {
        return DictType.builder()
                .dictType(dictType)
                .dictName(dictName)
                .description(description)
                .createdBy(createdBy)
                .status(EnableStatus.ENABLED.getValue())
                .build();
    }

    /**
     * 添加字典数据项
     *
     * @param dictLabel 字典标签
     * @param dictValue 字典值
     * @param sortOrder 排序
     * @param cssClass  样式属性
     */
    public void addDictData(String dictLabel, String dictValue, Integer sortOrder,
                            String cssClass) {
        addDictData(dictLabel,
                dictValue,
                sortOrder,
                cssClass,
                null,
                null);
    }

    /**
     * 添加字典数据项（含备注与状态）。
     * 备注与状态为空时沿用工厂默认值，由聚合根一次性完成数据项构造，
     * 避免调用方在聚合外修改子实体。
     *
     * @param dictLabel   字典标签
     * @param dictValue   字典值
     * @param sortOrder   排序
     * @param cssClass    样式属性
     * @param description 备注
     * @param status      状态，为空则使用默认值
     */
    public void addDictData(String dictLabel, String dictValue, Integer sortOrder,
                            String cssClass, String description, Integer status) {
        DictData dictData = DictData.create(this.dictType, dictLabel, dictValue,
                sortOrder, cssClass, this.createdBy);
        if (Objects.nonNull(description)) {
            dictData.setDescription(description);
        }
        if (Objects.nonNull(status)) {
            dictData.setStatus(EnableStatus.isEnabled(status)
                    ? EnableStatus.ENABLED.getValue() : EnableStatus.DISABLED.getValue());
        }
        this.dictDataList.add(dictData);
    }

    /**
     * 移除字典数据项
     *
     * @param dictValue 字典值
     */
    public void removeDictData(String dictValue) {
        this.dictDataList.removeIf(data -> dictValue.equals(data.getDictValue()));
    }

    /**
     * 获取不可变的字典数据项列表
     *
     * @return 不可变字典数据列表
     */
    public List<DictData> getDictDataList() {
        return Collections.unmodifiableList(this.dictDataList);
    }

}
