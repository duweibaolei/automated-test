package com.dwl.service.code_analysis.application.vo.analysis;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import com.dwl.service.code_analysis.application.vo.git.GitCommitVO;
import com.dwl.service.code_analysis.application.vo.scope.AffectedScopeVO;

/**
 * 变更分析详情视图对象
 * <p>
 * 聚合变更分析主体、影响范围与关联提交，供前端详情页一次性获取
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        变更分析详情视图对象
        
        聚合变更分析主体、影响范围与关联提交，供前端详情页一次性获取
        """)
public class ChangeAnalysisDetailVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更分析主体
     */
    @Schema(description = "变更分析主体")
    private ChangeAnalysisVO analysis;

    /**
     * 影响范围列表
     */
    @Schema(description = "影响范围列表")
    private List<AffectedScopeVO> scopes;

    /**
     * 关联提交列表
     */
    @Schema(description = "关联提交列表")
    private List<GitCommitVO> commits;
}
