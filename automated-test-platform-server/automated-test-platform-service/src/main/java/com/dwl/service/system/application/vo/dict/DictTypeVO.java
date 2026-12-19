package com.dwl.service.system.application.vo.dict;


import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.system.aggregate.DictType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * 字典类型视图对象
 * <p>
 * 应用层出参，不暴露领域对象，包含字典类型基本信息和数据项列表。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = DictType.class, includeSuperclass = false,
        exclude = {"description", "createdBy", "dictDataList"})
@Schema(description = """
        字典类型视图对象
        
        应用层出参，不暴露领域对象，包含字典类型基本信息和数据项列表。
        """)
public class DictTypeVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 备注
     */
    @Schema(description = "备注",
            example = "测试任务触发来源字典")
    private String remark;

    /**
     * 字典数据项列表
     */
    @Schema(description = "字典数据项列表")
    private List<DictDataVO> dataList;

    /**
     * 字典类型实体转 VO
     *
     * @param dictType 字典类型实体
     * @return 字典类型 VO
     */
    public static DictTypeVO from(DictType dictType) {
        return BeanCopyUtils.copy(dictType, DictTypeVO.class,
                (source, target) -> {
                    target.setRemark(source.getDescription());
                    target.dataList = BeanCopyUtils.copyList(source.getDictDataList(), DictDataVO.class);
                });
    }

}
