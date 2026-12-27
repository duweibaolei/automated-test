package com.dwl.service.system.application.handler.gitrepository;

import com.dwl.common.exception.BusinessException;
import com.dwl.grpc.client.exception.EngineCallFailedException;
import com.dwl.grpc.client.exception.EngineNotImplementedException;
import com.dwl.grpc.client.exception.EngineUnavailableException;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import com.dwl.model.domain.system.port.RepositoryBranchRemotePort;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import com.dwl.model.domain.system.repository.RepositoryBranchRepository;
import com.dwl.service.system.application.command.gitrepository.SyncRepositoryBranchesCommand;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchListVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.dwl.service.system.application.handler.gitrepository.command.SyncRepositoryBranchesCommandHandler;

/**
 * 同步仓库分支命令处理器测试
 * <p>
 * 覆盖同步成功、仓库不存在、引擎失败保留缓存、远端空分支四条路径，
 * 验证分支同步的整批替换语义与失败保护
 *
 * @Author ByDWL
 */
class SyncRepositoryBranchesCommandHandlerTest {

    private final GitRepositoryRepository gitRepositoryRepository = mock(GitRepositoryRepository.class);
    private final RepositoryBranchRepository repositoryBranchRepository = mock(RepositoryBranchRepository.class);
    private final RepositoryBranchRemotePort repositoryBranchRemotePort = mock(RepositoryBranchRemotePort.class);

    private final SyncRepositoryBranchesCommandHandler handler = new SyncRepositoryBranchesCommandHandler(
            gitRepositoryRepository, repositoryBranchRepository, repositoryBranchRemotePort);

    /**
     * 同步成功时应整批替换缓存并返回远端分支列表
     */
    @Test
    void shouldReplaceCacheAndReturnBranchesOnSuccess() {
        givenRepository();
        when(repositoryBranchRemotePort.listBranches(eq(1L), eq("https://example.com/repo.git"),
                eq("ssh_key"), eq("private-key"))).thenReturn(List.of(
                new RepositoryBranchRemotePort.RemoteBranch("main", true),
                new RepositoryBranchRemotePort.RemoteBranch("dev", false)));

        RepositoryBranchListVO result = handler.handle(command());

        assertThat(result.getBranches()).hasSize(2);
        assertThat(result.getBranches().get(0).get("branchName", String.class)).isEqualTo("main");
        assertThat(result.getBranches().get(0).getDefaultBranch()).isTrue();
        assertThat(result.getBranches().get(1).get("branchName", String.class)).isEqualTo("dev");
        assertThat(result.getBranches().get(1).getDefaultBranch()).isFalse();
        assertThat(result.getSyncedAt()).isNotNull();
        assertThat(result.isStale()).isFalse();

        ArgumentCaptor<List<RepositoryBranch>> captor = ArgumentCaptor.forClass(List.class);
        verify(repositoryBranchRepository).replaceByRepositoryId(eq(1L), captor.capture());
        List<RepositoryBranch> saved = captor.getValue();
        assertThat(saved).hasSize(2);
        assertThat(saved.getFirst().getBranchName()).isEqualTo("main");
        assertThat(saved.get(0).getIsDefault()).isEqualTo(1);
        assertThat(saved.get(0).getSyncedAt()).isEqualTo(result.getSyncedAt());
        assertThat(saved.get(1).getIsDefault()).isZero();
    }

    /**
     * 仓库不存在时应抛 6003 且不调用引擎
     */
    @Test
    void shouldThrowNotFoundWhenRepositoryMissing() {
        when(gitRepositoryRepository.findById(1L)).thenReturn(null);

        assertThatThrownBy(() -> handler.handle(command()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Git 仓库配置不存在");

        verify(repositoryBranchRemotePort, never()).listBranches(any(), any(), any(), any());
        verify(repositoryBranchRepository, never()).replaceByRepositoryId(anyLong(), anyList());
    }

    /**
     * 引擎传输失败时应抛 1501 且不覆盖已有缓存
     */
    @Test
    void shouldKeepCacheWhenEngineUnavailable() {
        givenRepository();
        when(repositoryBranchRemotePort.listBranches(eq(1L), eq("https://example.com/repo.git"),
                eq("ssh_key"), eq("private-key"))).thenThrow(new EngineUnavailableException("引擎不可达", null));

        assertThatThrownBy(() -> handler.handle(command()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("引擎不可达");

        verify(repositoryBranchRepository, never()).replaceByRepositoryId(anyLong(), anyList());
    }

    /**
     * 引擎业务失败时同样应抛 1501 且不覆盖已有缓存
     */
    @Test
    void shouldKeepCacheWhenEngineCallFailed() {
        givenRepository();
        when(repositoryBranchRemotePort.listBranches(eq(1L), eq("https://example.com/repo.git"),
                eq("ssh_key"), eq("private-key"))).thenThrow(
                new EngineCallFailedException("ListBranches", 1501, "远端鉴权失败"));

        assertThatThrownBy(() -> handler.handle(command()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("远端鉴权失败");

        verify(repositoryBranchRepository, never()).replaceByRepositoryId(anyLong(), anyList());
    }

    /**
     * 引擎未实现分支枚举能力时应抛 1501 且不覆盖已有缓存
     */
    @Test
    void shouldKeepCacheWhenEngineNotImplemented() {
        givenRepository();
        when(repositoryBranchRemotePort.listBranches(eq(1L), eq("https://example.com/repo.git"),
                eq("ssh_key"), eq("private-key"))).thenThrow(
                new EngineNotImplementedException("ListBranches", 501, "引擎未启用分支枚举"));

        assertThatThrownBy(() -> handler.handle(command()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("分支枚举");

        verify(repositoryBranchRepository, never()).replaceByRepositoryId(anyLong(), anyList());
    }

    /**
     * 远端空分支时应整批替换为空并返回空列表
     */
    @Test
    void shouldClearCacheWhenRemoteBranchesEmpty() {
        givenRepository();
        when(repositoryBranchRemotePort.listBranches(eq(1L), eq("https://example.com/repo.git"),
                eq("ssh_key"), eq("private-key"))).thenReturn(List.of());

        RepositoryBranchListVO result = handler.handle(command());

        assertThat(result.getBranches()).isEmpty();
        assertThat(result.getSyncedAt()).isNotNull();
        assertThat(result.isStale()).isFalse();
        verify(repositoryBranchRepository).replaceByRepositoryId(eq(1L), eq(List.of()));
    }

    /**
     * 构造同步仓库分支命令
     *
     * @return 同步仓库分支命令
     */
    private SyncRepositoryBranchesCommand command() {
        return SyncRepositoryBranchesCommand.builder().repoId(1L).build();
    }

    /**
     * 准备仓库桩
     */
    private void givenRepository() {
        when(gitRepositoryRepository.findById(1L)).thenReturn(GitRepository.builder()
                .repoUrl("https://example.com/repo.git")
                .credentialType("ssh_key")
                .credentialKey("private-key")
                .build());
    }
}
