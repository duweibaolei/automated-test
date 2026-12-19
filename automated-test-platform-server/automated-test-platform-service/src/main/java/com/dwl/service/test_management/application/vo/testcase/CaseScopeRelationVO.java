package com.dwl.service.test_management.application.vo.testcase;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 用例覆盖范围视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = CaseScopeRelation.class, includeSuperclass = false)
@Schema(description = "用例覆盖范围视图对象")
public class CaseScopeRelationVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;
}
