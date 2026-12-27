package com.dwl.service.test_management.application.handler.changeanalysis;

import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.port.AffectedScopeQueryPort;
import com.dwl.model.domain.test_management.port.AffectedScopeSnapshot;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import com.dwl.model.domain.test_management.repository.TestCaseRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 变更分析业务链路自动生成处理器测试
 * <p>
 * 覆盖按影响范围生成链路并绑定用例、已存在时幂等返回、无可用影响范围时跳过
 *
 * @Author ByDWL
 */
class ChangeBusinessLinkGenerationHandlerTest {

    private final BusinessLinkRepository businessLinkRepository = mock(BusinessLinkRepository.class);
    private final AffectedScopeQueryPort affectedScopeQueryPort = mock(AffectedScopeQueryPort.class);
    private final AffectedCaseSelectionPort affectedCaseSelectionPort = mock(AffectedCaseSelectionPort.class);
    private final TestCaseRepository testCaseRepository = mock(TestCaseRepository.class);

    private final ChangeBusinessLinkGenerationHandler handler = new ChangeBusinessLinkGenerationHandler(
            businessLinkRepository, affectedScopeQueryPort, affectedCaseSelectionPort, testCaseRepository);

    @Test
    @DisplayName("按影响范围创建自动来源链路并绑定圈选用例")
    void shouldCreateAutoLinkAndBindCases() {
        when(businessLinkRepository.findByAnalysisId(7L)).thenReturn(null);
        when(affectedScopeQueryPort.findScopeSnapshots(7L)).thenReturn(List.of(
                new AffectedScopeSnapshot("frontend_page", "登录页", "src/pages/Login.vue"),
                new AffectedScopeSnapshot("backend_api", "登录接口", "src/api/login")));
        when(businessLinkRepository.nextLinkNo()).thenReturn("BL-0001");
        when(businessLinkRepository.save(any())).thenAnswer(invocation -> {
            BusinessLink link = invocation.getArgument(0);
            link.setId(88L);
            return link;
        });
        when(affectedCaseSelectionPort.findSelectedCaseIds(7L)).thenReturn(List.of(101L, 102L));

        Long linkId = handler.generateForAnalysis(7L);

        assertThat(linkId).isEqualTo(88L);
        ArgumentCaptor<BusinessLink> linkCaptor = ArgumentCaptor.forClass(BusinessLink.class);
        verify(businessLinkRepository).save(linkCaptor.capture());
        BusinessLink saved = linkCaptor.getValue();
        assertThat(saved.getSource()).isEqualTo("auto");
        assertThat(saved.getAnalysisId()).isEqualTo(7L);
        assertThat(saved.getLinkNo()).isEqualTo("BL-0001");
        assertThat(saved.getNodes()).hasSize(2);
        assertThat(saved.getNodes().get(0).getNodeIdentifier()).isEqualTo("src/pages/Login");
        verify(testCaseRepository).addLinkRelations(101L, List.of(88L));
        verify(testCaseRepository).addLinkRelations(102L, List.of(88L));
    }

    @Test
    @DisplayName("分析已生成链路时幂等返回已有链路")
    void shouldReturnExistingLinkWhenAlreadyGenerated() {
        BusinessLink existing = mock(BusinessLink.class);
        when(existing.getId()).thenReturn(66L);
        when(businessLinkRepository.findByAnalysisId(7L)).thenReturn(existing);

        Long linkId = handler.generateForAnalysis(7L);

        assertThat(linkId).isEqualTo(66L);
        verify(businessLinkRepository, never()).save(any());
        verifyNoInteractions(affectedScopeQueryPort, affectedCaseSelectionPort);
    }

    @Test
    @DisplayName("没有可用影响范围时跳过生成")
    void shouldSkipWhenNoEffectiveScopes() {
        when(businessLinkRepository.findByAnalysisId(7L)).thenReturn(null);
        when(affectedScopeQueryPort.findScopeSnapshots(7L)).thenReturn(List.of());

        Long linkId = handler.generateForAnalysis(7L);

        assertThat(linkId).isNull();
        verify(businessLinkRepository, never()).save(any());
    }

    @Test
    @DisplayName("缺少分析 ID 时跳过生成")
    void shouldSkipWhenAnalysisIdMissing() {
        Long linkId = handler.generateForAnalysis(null);

        assertThat(linkId).isNull();
        verifyNoInteractions(businessLinkRepository, affectedScopeQueryPort);
    }
}
