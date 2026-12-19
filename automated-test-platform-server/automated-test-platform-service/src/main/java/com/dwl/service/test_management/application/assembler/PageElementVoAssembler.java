package com.dwl.service.test_management.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.test_management.aggregate.PageElement;
import com.dwl.service.test_management.application.vo.element.PageElementVO;
import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 页面元素装配器
 * <p>
 * 只做领域对象与视图对象之间的字段映射，不含业务规则
 *
 * @Author ByDWL
 */
@Schema(description = """
        页面元素装配器
        
        只做领域对象与视图对象之间的字段映射，不含业务规则
        """)
public final class PageElementVoAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private PageElementVoAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 聚合根转视图对象
     *
     * @param pageElement 页面元素聚合根
     * @return 页面元素视图对象
     */
    public static PageElementVO toVO(PageElement pageElement) {
        return BeanCopyUtils.copy(pageElement, PageElementVO.class);
    }
}
