package com.dwl.service.code_analysis.infrastructure.engine;

import com.dwl.grpc.client.EngineGrpcClient;
import com.dwl.grpc.client.engine.EngineDiffQuery;
import com.dwl.grpc.client.engine.EngineDiffResult;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.service.code_analysis.application.port.EngineAnalysisPort;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisRequest;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * gRPC 引擎分析适配器测试
 * <p>
 * 覆盖空差异（根提交空基线）跳过影响分析、不向引擎传入空变更文件列表
 *
 * @Author ByDWL
 */
class GrpcEngineAnalysisAdapterTest {

    private final EngineGrpcClient engineGrpcClient = mock(EngineGrpcClient.class);
    private final EngineAnalysisPort fallback = mock(EngineAnalysisPort.class);
    private final GitRepositoryInfoPort gitRepositoryInfoPort = mock(GitRepositoryInfoPort.class);

    private final GrpcEngineAnalysisAdapter adapter = new GrpcEngineAnalysisAdapter(
            engineGrpcClient, fallback, gitRepositoryInfoPort, true);

    /**
     * 差异为空时应跳过引擎影响分析并返回空影响范围
     */
    @Test
    @DisplayName("空差异跳过影响分析返回空影响范围")
    void shouldSkipImpactAnalysisWhenDiffEmpty() {
        when(gitRepositoryInfoPort.findRepoInfo(1L)).thenReturn(Optional.of(
                new GitRepositoryInfo(1L, "https://example.com/repo.git", "master", "none", "", null)));
        when(engineGrpcClient.computeDiff(any(EngineDiffQuery.class)))
                .thenReturn(new EngineDiffResult(200, "给定提交之间没有差异", false, List.of()));

        EngineAnalysisResult result = adapter.analyze(EngineAnalysisRequest.builder()
                .repoId(1L)
                .branch("master")
                .startCommitHash("root-hash")
                .endCommitHash("root-hash")
                .commitMessages(List.of("第一次整理项目"))
                .build());

        assertThat(result.getChangedFilePaths()).isEmpty();
        assertThat(result.getAffectedScopes()).isEmpty();
        verify(engineGrpcClient, never()).analyzeImpact(any());
    }
}
