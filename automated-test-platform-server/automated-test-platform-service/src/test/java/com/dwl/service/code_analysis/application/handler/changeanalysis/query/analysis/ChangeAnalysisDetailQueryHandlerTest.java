package com.dwl.service.code_analysis.application.handler.changeanalysis.query.analysis;

import com.dwl.common.enums.SourceType;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisCommitMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.dao.code_analysis.mapper.GitCommitMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.valueobject.DiffPatch;
import com.dwl.service.code_analysis.application.query.ChangeAnalysisDetailQuery;
import com.dwl.service.code_analysis.application.support.AnalysisJsonAssembler;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisDetailVO;
import com.dwl.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 变更分析详情查询处理器测试
 * <p>
 * 覆盖 TD-260 的详情完整性字段：变更文件列表、变更规模、差异补丁截断标记与风险评分依据
 * 只在详情返回，列表主体不再携带原始 JSON 与补丁字段。
 *
 * @Author ByDWL
 */
class ChangeAnalysisDetailQueryHandlerTest {

    private final ChangeAnalysisMapper changeAnalysisMapper = mock(ChangeAnalysisMapper.class);
    private final AffectedScopeMapper affectedScopeMapper = mock(AffectedScopeMapper.class);
    private final ChangeAnalysisCommitMapper changeAnalysisCommitMapper = mock(ChangeAnalysisCommitMapper.class);
    private final GitCommitMapper gitCommitMapper = mock(GitCommitMapper.class);

    private final ChangeAnalysisDetailQueryHandler handler = new ChangeAnalysisDetailQueryHandler(
            changeAnalysisMapper, affectedScopeMapper, changeAnalysisCommitMapper, gitCommitMapper);

    /**
     * 详情应补齐变更文件列表、规模、截断标记与风险评分依据
     */
    @Test
    @DisplayName("详情补齐变更文件列表、规模、截断标记与风险评分依据")
    void shouldAttachCompletenessFieldsInDetail() {
        ChangeAnalysis analysis = ChangeAnalysis.create("AN-20261228-0001", 1L, "master", "a1b2c3", "d4e5f6",
                SourceType.MANUAL.getCode(), 7L);
        analysis.setId(100L);
        analysis.setChangedFiles(3);
        analysis.setAdditions(120);
        analysis.setDeletions(45);
        analysis.recordChangedFileList(AnalysisJsonAssembler.toPathsJson(List.of("a/B.java", "c/D.vue")));
        analysis.recordDiffPatch(DiffPatch.of("@@ patch @@", true));
        analysis.setRiskScore(62);
        analysis.setRiskFactors("[{\"code\":\"RISK_LEVEL\",\"name\":\"AI 风险等级\",\"score\":50,\"description\":\"AI 风险等级：high\"}]");
        when(changeAnalysisMapper.selectById(100L)).thenReturn(analysis);
        when(affectedScopeMapper.selectList(any())).thenReturn(List.of());
        when(changeAnalysisCommitMapper.selectList(any())).thenReturn(List.of());

        ChangeAnalysisDetailVO detail = handler.handle(ChangeAnalysisDetailQuery.builder().analysisId(100L).build());

        assertThat(detail.getChangedFilePaths()).containsExactly("a/B.java", "c/D.vue");
        assertThat(detail.getChangedFiles()).isEqualTo(3);
        assertThat(detail.getAdditions()).isEqualTo(120);
        assertThat(detail.getDeletions()).isEqualTo(45);
        assertThat(detail.getDiffTruncated()).isTrue();
        assertThat(detail.getRiskScore()).isEqualTo(62);
        assertThat(detail.getRiskFactors()).hasSize(1);
        assertThat(detail.getRiskFactors().getFirst().getCode()).isEqualTo("RISK_LEVEL");
        assertThat(detail.getScopes()).isEmpty();
        assertThat(detail.getCommits()).isEmpty();
        assertThat(detail.getAnalysis().getId()).isEqualTo(100L);
    }

    /**
     * 历史数据缺少变更文件、截断标记与评分时，完整性字段应按空值安全返回
     */
    @Test
    @DisplayName("历史数据缺失完整性字段时按空值返回")
    void shouldReturnSafeDefaultsWhenCompletenessMissing() {
        ChangeAnalysis analysis = ChangeAnalysis.create("AN-20261228-0002", 1L, "master", "a1b2c3", "d4e5f6",
                SourceType.AUTO.getCode(), null);
        analysis.setId(101L);
        when(changeAnalysisMapper.selectById(101L)).thenReturn(analysis);
        when(affectedScopeMapper.selectList(any())).thenReturn(List.of());
        when(changeAnalysisCommitMapper.selectList(any())).thenReturn(List.of());

        ChangeAnalysisDetailVO detail = handler.handle(ChangeAnalysisDetailQuery.builder().analysisId(101L).build());

        assertThat(detail.getChangedFilePaths()).isEmpty();
        assertThat(detail.getChangedFiles()).isNull();
        assertThat(detail.getDiffTruncated()).isFalse();
        assertThat(detail.getRiskScore()).isNull();
        assertThat(detail.getRiskFactors()).isEmpty();
    }

    /**
     * 分析不存在时应抛出业务异常
     */
    @Test
    @DisplayName("分析不存在时抛出业务异常")
    void shouldThrowWhenAnalysisMissing() {
        when(changeAnalysisMapper.selectById(404L)).thenReturn(null);

        assertThatThrownBy(() -> handler.handle(ChangeAnalysisDetailQuery.builder().analysisId(404L).build()))
                .isInstanceOf(BusinessException.class);
    }
}