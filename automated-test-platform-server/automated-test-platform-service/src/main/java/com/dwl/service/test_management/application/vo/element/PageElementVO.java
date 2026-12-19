package com.dwl.service.test_management.application.vo.element;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 页面元素视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = PageElement.class, includeSuperclass = false)
@Schema(description = "页面元素视图对象")
public class PageElementVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;
}
