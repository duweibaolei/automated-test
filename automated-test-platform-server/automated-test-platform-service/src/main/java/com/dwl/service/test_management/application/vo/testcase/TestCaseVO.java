package com.dwl.service.test_management.application.vo.testcase;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.test_management.aggregate.TestCase;
import com.dwl.service.test_management.application.vo.dataset.CaseDataSetBriefVO;
import com.dwl.service.test_management.application.vo.link.CaseLinkBriefVO;
import com.dwl.service.test_management.application.vo.tag.CaseTagBriefVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.util.List;

/**
 * 测试用例视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = TestCase.class, includeSuperclass = false,
        exclude = {"generationSource", "projectId", "versionId", "steps", "versions",
                "tagRelations", "linkRelations", "analysisRelations", "scopeRelations"})
@Schema(description = "测试用例视图对象")
public class TestCaseVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 已绑定的标签列表
     */
    @Schema(description = "已绑定的标签列表")
    private List<CaseTagBriefVO> tags;

    /**
     * 已绑定的业务链路列表
     */
    @Schema(description = "已绑定的业务链路列表")
    private List<CaseLinkBriefVO> links;

    /**
     * 已绑定的测试数据集列表
     */
    @Schema(description = "已绑定的测试数据集列表")
    private List<CaseDataSetBriefVO> dataSets;
}
