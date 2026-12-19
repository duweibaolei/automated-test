package com.dwl.service.test_management.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import com.dwl.model.domain.test_management.entity.CaseStep;
import com.dwl.model.domain.test_management.entity.CaseVersion;
import com.dwl.service.test_management.application.dto.CaseScopeDTO;
import com.dwl.service.test_management.application.vo.dataset.CaseDataSetBriefVO;
import com.dwl.service.test_management.application.vo.link.CaseLinkBriefVO;
import com.dwl.service.test_management.application.vo.tag.CaseTagBriefVO;
import com.dwl.service.test_management.application.vo.testcase.CaseScopeRelationVO;
import com.dwl.service.test_management.application.vo.testcase.TestCaseDetailVO;
import com.dwl.service.test_management.application.vo.testcase.TestCaseVO;
import com.dwl.service.test_management.application.vo.testcase.step.CaseStepVO;
import com.dwl.service.test_management.application.vo.testcase.version.CaseVersionVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 测试用例装配器
 * <p>
 * 只做领域对象与出入参之间的字段映射，不含业务规则
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试用例装配器
        
        只做领域对象与出入参之间的字段映射，不含业务规则
        """)
public final class TestCaseVoAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private TestCaseVoAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 聚合根转列表视图对象
     *
     * @param testCase 用例聚合根
     * @return 用例视图对象
     */
    public static TestCaseVO toVO(TestCase testCase) {
        return BeanCopyUtils.copy(testCase, TestCaseVO.class);
    }

    /**
     * 聚合根、覆盖范围与绑定关系转详情视图对象
     *
     * @param testCase  用例聚合根
     * @param relations 覆盖范围列表
     * @param tags      已绑定标签列表
     * @param links     已绑定链路列表
     * @param dataSets  已绑定测试数据集列表
     * @param steps     步骤列表
     * @return 用例详情视图对象
     */
    public static TestCaseDetailVO toDetailVO(TestCase testCase, List<CaseScopeRelation> relations,
                                              List<CaseTag> tags, List<BusinessLink> links,
                                              List<TestDataSet> dataSets, List<CaseStep> steps) {
        TestCaseDetailVO vo = BeanCopyUtils.copy(testCase, TestCaseDetailVO.class);
        vo.setScopeRelations(toScopeVOs(relations));
        vo.setTags(toTagBriefVOs(tags));
        vo.setLinks(toLinkBriefVOs(links));
        vo.setDataSets(toDataSetBriefVOs(dataSets));
        vo.setSteps(toStepVOs(steps));
        return vo;
    }

    /**
     * 测试数据集聚合根转已绑定数据集视图对象
     *
     * @param dataSets 数据集列表
     * @return 已绑定数据集视图对象列表
     */
    public static List<CaseDataSetBriefVO> toDataSetBriefVOs(List<TestDataSet> dataSets) {
        return BeanCopyUtils.copyList(dataSets, CaseDataSetBriefVO.class);
    }

    /**
     * 标签聚合根转已绑定标签视图对象
     *
     * @param tags 标签列表
     * @return 已绑定标签视图对象列表
     */
    public static List<CaseTagBriefVO> toTagBriefVOs(List<CaseTag> tags) {
        return BeanCopyUtils.copyList(tags, CaseTagBriefVO.class);
    }

    /**
     * 链路聚合根转已绑定链路视图对象
     *
     * @param links 链路列表
     * @return 已绑定链路视图对象列表
     */
    public static List<CaseLinkBriefVO> toLinkBriefVOs(List<BusinessLink> links) {
        return BeanCopyUtils.copyList(links, CaseLinkBriefVO.class);
    }

    /**
     * 覆盖范围实体转视图对象
     *
     * @param relations 覆盖范围列表
     * @return 覆盖范围视图对象列表
     */
    public static List<CaseScopeRelationVO> toScopeVOs(List<CaseScopeRelation> relations) {
        return BeanCopyUtils.copyList(relations, CaseScopeRelationVO.class);
    }

    /**
     * 版本实体转视图对象
     *
     * @param versions       版本列表
     * @param currentVersion 用例当前版本号
     * @return 版本视图对象列表
     */
    public static List<CaseVersionVO> toVersionVOs(List<CaseVersion> versions, Integer currentVersion) {
        return BeanCopyUtils.copyList(versions, CaseVersionVO.class, (version, vo) ->
                vo.set("isCurrent", Objects.nonNull(version.getVersion())
                        && version.getVersion().equals(currentVersion)));
    }

    /**
     * 步骤实体转视图对象
     *
     * @param steps 步骤列表
     * @return 步骤视图对象列表
     */
    public static List<CaseStepVO> toStepVOs(List<CaseStep> steps) {
        return BeanCopyUtils.copyList(steps, CaseStepVO.class);
    }

    /**
     * 覆盖范围入参转实体
     *
     * @param caseId 用例 ID
     * @param scopes 覆盖范围入参列表
     * @return 覆盖范围实体列表
     */
    public static List<CaseScopeRelation> toScopeRelations(Long caseId, List<CaseScopeDTO> scopes) {
        if (Objects.isNull(scopes) || scopes.isEmpty()) {
            return List.of();
        }
        List<CaseScopeRelation> relations = new ArrayList<>(scopes.size());
        for (CaseScopeDTO scope : scopes) {
            if (Objects.isNull(scope)) {
                continue;
            }
            relations.add(CaseScopeRelation.create(caseId, scope.getScopeType(), scope.getScopePathPattern()));
        }
        return relations;
    }
}
