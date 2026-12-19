package com.dwl.service.system.application.vo.dict;


import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.system.entity.DictData;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 字典数据视图对象
 * <p>
 * 应用层出参，不暴露领域对象，包含字典数据项的基本信息。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = DictData.class, includeSuperclass = false,
        exclude = {"dictType", "sortOrder", "cssClass", "description", "createdBy"})
@Schema(description = """
        字典数据视图对象
        
        应用层出参，不暴露领域对象，包含字典数据项的基本信息。
        """)
public class DictDataVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排序（升序）
     */
    @Schema(description = "排序（升序）",
            example = "1")
    private Integer sort;

    /**
     * 备注
     */
    @Schema(description = "备注",
            example = "手动触发测试任务")
    private String remark;

    /**
     * 字典数据实体转 VO
     *
     * @param data 字典数据实体
     * @return 字典数据 VO
     */
    public static DictDataVO from(DictData data) {
        return BeanCopyUtils.copy(data, DictDataVO.class, (source, target) -> {
            target.setSort(source.getSortOrder());
            target.setRemark(source.getDescription());
        });
    }

}
