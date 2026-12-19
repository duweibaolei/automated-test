package com.dwl.service.test_management.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.LinkNode;
import com.dwl.service.test_management.application.vo.link.BusinessLinkVO;
import com.dwl.service.test_management.application.vo.link.LinkNodeVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 业务链路装配器
 * <p>
 * 只做领域对象与视图对象之间的字段映射，不含业务规则
 *
 * @Author ByDWL
 */
@Schema(description = """
        业务链路装配器
        
        只做领域对象与视图对象之间的字段映射，不含业务规则
        """)
public final class BusinessLinkVoAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private BusinessLinkVoAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 聚合根与节点列表转视图对象
     *
     * @param businessLink 业务链路聚合根
     * @param nodes        节点列表
     * @param caseCount    关联用例数量
     * @return 业务链路视图对象
     */
    public static BusinessLinkVO toVO(BusinessLink businessLink, List<LinkNode> nodes, Integer caseCount) {
        return BeanCopyUtils.copy(businessLink, BusinessLinkVO.class, (source, target) -> {
            target.setUpdatedBy(Objects.isNull(source.getLastModifiedBy())
                    ? null : String.valueOf(source.getLastModifiedBy()));
            target.setCaseCount(Objects.isNull(caseCount) ? 0 : caseCount);
            target.setNodes(toNodeVOs(nodes));
        });
    }

    /**
     * 节点实体列表转视图对象列表
     *
     * @param nodes 节点列表
     * @return 节点视图对象列表
     */
    public static List<LinkNodeVO> toNodeVOs(List<LinkNode> nodes) {
        return BeanCopyUtils.copyList(nodes, LinkNodeVO.class);
    }
}
