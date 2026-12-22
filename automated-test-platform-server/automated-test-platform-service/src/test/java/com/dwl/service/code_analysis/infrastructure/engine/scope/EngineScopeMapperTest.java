package com.dwl.service.code_analysis.infrastructure.engine.scope;

import com.dwl.common.enums.code_analysis.FileChangeType;
import com.dwl.common.enums.code_analysis.impact.ImpactKind;
import com.dwl.grpc.client.engine.EngineFileDiff;
import com.dwl.grpc.client.engine.EngineImpactResult;
import com.dwl.grpc.client.engine.EngineScopeImpact;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 引擎影响范围映射器测试
 *
 * @Author ByDWL
 */
class EngineScopeMapperTest {

    /**
     * 前端路由回填后应通过依据中的源码路径恢复文件变更类型
     */
    @Test
    void shouldResolveChangeTypeFromEvidenceWhenScopePathIsRoute() {
        EngineScopeImpact impact = new EngineScopeImpact(
                "frontend_page",
                "登录页",
                "/login",
                List.of("web/src/pages/Login.vue"),
                ImpactKind.CHANGED_FILE.getCode(),
                "变更文件：web/src/pages/Login.vue（前端路由：/login）");
        EngineFileDiff fileDiff = new EngineFileDiff(
                "web/src/pages/Login.vue", FileChangeType.MODIFIED.getCode(),
                12, 3, "", List.of(1), List.of(2));

        List<EngineAnalysisResult.AffectedScopeDraft> scopes = EngineScopeMapper.map(
                new EngineImpactResult(200, "OK", List.of(impact)), List.of(fileDiff));

        assertThat(scopes).hasSize(1);
        assertThat(scopes.getFirst().getScopePath()).isEqualTo("/login");
        assertThat(scopes.getFirst().getChangeType()).isEqualTo(FileChangeType.MODIFIED.getCode());
    }

    /**
     * 依赖方条目即使路径能匹配文件，也应保持 unknown
     */
    @Test
    void shouldKeepDependentScopeChangeTypeUnknown() {
        EngineScopeImpact impact = new EngineScopeImpact(
                "frontend_page",
                "登录页",
                "web/src/pages/Login.vue",
                List.of(),
                ImpactKind.DIRECT_DEPENDENT.getCode(),
                "直接依赖");
        EngineFileDiff fileDiff = new EngineFileDiff(
                "web/src/pages/Login.vue", FileChangeType.MODIFIED.getCode(),
                1, 0, "", List.of(1), List.of());

        List<EngineAnalysisResult.AffectedScopeDraft> scopes = EngineScopeMapper.map(
                new EngineImpactResult(200, "OK", List.of(impact)), List.of(fileDiff));

        assertThat(scopes).hasSize(1);
        assertThat(scopes.getFirst().getChangeType()).isEqualTo(FileChangeType.UNKNOWN.getCode());
    }

    /**
     * 依据中的路径只是前缀但边界不完整时不得误配变更类型
     */
    @Test
    void shouldNotMatchChangeTypeWhenEvidencePathBoundaryIsInvalid() {
        EngineScopeImpact impact = new EngineScopeImpact(
                "frontend_page",
                "登录页",
                "/login",
                List.of(),
                ImpactKind.CHANGED_FILE.getCode(),
                "变更文件：web/src/pages/Login.vue.bak（前端路由：/login）");
        EngineFileDiff fileDiff = new EngineFileDiff(
                "web/src/pages/Login.vue", FileChangeType.MODIFIED.getCode(),
                1, 0, "", List.of(1), List.of());

        List<EngineAnalysisResult.AffectedScopeDraft> scopes = EngineScopeMapper.map(
                new EngineImpactResult(200, "OK", List.of(impact)), List.of(fileDiff));

        assertThat(scopes).hasSize(1);
        assertThat(scopes.getFirst().getChangeType()).isEqualTo(FileChangeType.UNKNOWN.getCode());
    }
}
