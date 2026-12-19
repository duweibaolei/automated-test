package com.dwl.service.test_management.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.service.test_management.application.vo.tag.CaseTagVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 用例标签装配器
 * <p>
 * 只做领域对象与视图对象之间的字段映射，不含业务规则
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例标签装配器
        
        只做领域对象与视图对象之间的字段映射，不含业务规则
        """)
public final class CaseTagVoAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private CaseTagVoAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 聚合根转视图对象
     *
     * @param caseTag        用例标签聚合根
     * @param boundCaseCount 绑定用例数量
     * @return 用例标签视图对象
     */
    public static CaseTagVO toVO(CaseTag caseTag, Integer boundCaseCount) {
        return BeanCopyUtils.copy(caseTag, CaseTagVO.class, (source, target) ->
                target.setBoundCaseCount(Objects.isNull(boundCaseCount) ? 0 : boundCaseCount));
    }
}
