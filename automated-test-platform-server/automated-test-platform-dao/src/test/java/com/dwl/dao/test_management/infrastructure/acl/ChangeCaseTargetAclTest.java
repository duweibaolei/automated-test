package com.dwl.dao.test_management.infrastructure.acl;

import com.dwl.common.enums.code_analysis.impact.ImpactKind;
import com.dwl.common.enums.testmanagement.ScopeType;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.dao.code_analysis.mapper.ChangeAnalysisMapper;
import com.dwl.dao.test_management.mapper.testcase.TestCaseMapper;
import com.dwl.dao.test_management.mapper.testcase.scope.CaseScopeRelationMapper;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.code_analysis.port.ChangeCaseTarget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 自动生成用例目标查询 ACL 测试
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class ChangeCaseTargetAclTest {

    @Mock
    private ChangeAnalysisMapper changeAnalysisMapper;

    @Mock
    private AffectedScopeMapper affectedScopeMapper;

    @Mock
    private CaseScopeRelationMapper caseScopeRelationMapper;

    @Mock
    private TestCaseMapper testCaseMapper;

    @InjectMocks
    private ChangeCaseTargetAcl changeCaseTargetAcl;

    /**
     * 没有用例范围规则时，应使用前端路由兜底，并把变更文件源码路径带入生成需求
     */
    @Test
    void shouldFallbackToRouteScopeAndKeepChangedSourcePaths() {
        Long analysisId = 1001L;
        ChangeAnalysis analysis = mock(ChangeAnalysis.class);
        AffectedScope changedFile = mock(AffectedScope.class);
        AffectedScope routePage = mock(AffectedScope.class);

        when(changeAnalysisMapper.selectById(analysisId)).thenReturn(analysis);
        when(analysis.getAiTestSuggestion()).thenReturn("为登录页生成用例");
        when(affectedScopeMapper.selectList(any())).thenReturn(List.of(changedFile, routePage));
        when(caseScopeRelationMapper.selectList(any())).thenReturn(List.of());

        when(changedFile.getScopePath()).thenReturn("web/src/pages/Login.vue");
        when(changedFile.getImpactKind()).thenReturn(ImpactKind.CHANGED_FILE.getCode());

        when(routePage.getScopeType()).thenReturn(ScopeType.FRONTEND_PAGE.getCode());
        when(routePage.getScopePath()).thenReturn("/login");
        when(routePage.getImpactKind()).thenReturn(ImpactKind.CHANGED_FILE.getCode());
        when(routePage.getSelectedForRegression()).thenReturn(1);

        List<ChangeCaseTarget> targets = changeCaseTargetAcl.resolveTargets(analysisId);

        assertThat(targets).hasSize(1);
        ChangeCaseTarget target = targets.getFirst();
        assertThat(target.pageUrl()).isEqualTo("/login");
        assertThat(target.moduleName()).isEqualTo("login");
        assertThat(target.changedPaths()).containsExactly("web/src/pages/Login.vue");
        assertThat(target.requirement())
                .contains("为登录页生成用例")
                .contains("web/src/pages/Login.vue");
    }
}
