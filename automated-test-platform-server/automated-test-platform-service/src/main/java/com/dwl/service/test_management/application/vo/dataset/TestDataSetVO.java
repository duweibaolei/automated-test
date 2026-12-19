package com.dwl.service.test_management.application.vo.dataset;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.util.Map;

/**
 * 测试数据集视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = TestDataSet.class, includeSuperclass = false)
@Schema(description = "测试数据集视图对象")
public class TestDataSetVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 数据内容 (解析后的键值对，解析失败时为空)
     */
    @Schema(description = "数据内容 (解析后的键值对，解析失败时为空)")
    private Map<String, Object> content;
}
