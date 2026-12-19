package com.dwl.service.test_management.application.vo.dataset;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 用例已绑定测试数据集视图对象
 * <p>
 * 只保留展示所需的标识与名称
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = TestDataSet.class, includeSuperclass = false,
        exclude = {"description", "dataJson", "source", "createdBy"})
@Schema(description = """
        用例已绑定测试数据集视图对象
        
        只保留展示所需的标识与名称
        """)
public class CaseDataSetBriefVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 数据集 ID
     */
    @Schema(description = "数据集 ID",
            example = "1")
    private Long id;
}
