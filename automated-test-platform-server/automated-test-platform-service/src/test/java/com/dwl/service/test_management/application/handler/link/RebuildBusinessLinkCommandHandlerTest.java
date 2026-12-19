package com.dwl.service.test_management.application.handler.link;

import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.LinkNode;
import com.dwl.model.domain.test_management.port.AffectedScopeQueryPort;
import com.dwl.model.domain.test_management.port.AffectedScopeSnapshot;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import com.dwl.service.test_management.application.command.link.RebuildBusinessLinkCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * 业务链路重建测试
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class RebuildBusinessLinkCommandHandlerTest {

    @Mock
    private BusinessLinkRepository businessLinkRepository;

    @Mock
    private AffectedScopeQueryPort affectedScopeQueryPort;

    @InjectMocks
    private RebuildBusinessLinkCommandHandler handler;

    @Test
    @SuppressWarnings("unchecked")
    void shouldNormalizeDeduplicateAndTruncateNodes() {
        when(businessLinkRepository.findById(7L)).thenReturn(BusinessLink.builder().id(7L).build());
        String longPath = "backend_service/" + "a".repeat(530) + ".java";
        when(affectedScopeQueryPort.findScopeSnapshots(3L)).thenReturn(List.of(
                snapshot("frontend_page", "登录页", ".\\v1.2\\src\\views\\Login.vue"),
                snapshot("frontend_page", "重复登录页", "./v1.2/src/views/Login.vue"),
                snapshot("backend_service", "长服务", longPath),
                snapshot("unknown", "未知类型", "src/Unknown.java"),
                snapshot("backend_api", "空白路径", " ")));

        int count = handler.handle(RebuildBusinessLinkCommand.builder().linkId(7L).analysisId(3L).build());

        ArgumentCaptor<List<LinkNode>> nodesCaptor = ArgumentCaptor.forClass(List.class);
        verify(businessLinkRepository).replaceNodes(eq(7L), nodesCaptor.capture());
        List<LinkNode> nodes = nodesCaptor.getValue();
        assertThat(count).isEqualTo(2);
        assertThat(nodes).hasSize(2);
        assertThat(nodes.get(0).getNodeIdentifier()).isEqualTo("src/views/Login");
        assertThat(nodes.get(0).getNodeName()).isEqualTo("登录页");
        assertThat(nodes.get(0).getNodeOrder()).isEqualTo(1);
        assertThat(nodes.get(1).getNodeIdentifier()).hasSize(512).startsWith("backend_service/");
        assertThat(nodes.get(1).getNodeOrder()).isEqualTo(2);
    }

    @Test
    void shouldSkipReplaceWhenNoUsableScope() {
        when(businessLinkRepository.findById(7L)).thenReturn(BusinessLink.builder().id(7L).build());
        when(affectedScopeQueryPort.findScopeSnapshots(3L)).thenReturn(List.of(
                snapshot("unknown", "未知类型", "src/Unknown.java")));

        int count = handler.handle(RebuildBusinessLinkCommand.builder().linkId(7L).analysisId(3L).build());

        assertThat(count).isZero();
        verify(businessLinkRepository, never()).replaceNodes(eq(7L), anyList());
    }

    private AffectedScopeSnapshot snapshot(String type, String name, String path) {
        return new AffectedScopeSnapshot(type, name, path);
    }
}
