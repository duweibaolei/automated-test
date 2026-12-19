package com.dwl.service.code_analysis.application.assembler.impactgraph;

import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.service.code_analysis.application.support.AnalysisJsonAssembler;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphEdgeVO;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphNodeVO;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphVO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.IMPACT_GRAPH_MAX_EDGES;
import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.IMPACT_GRAPH_MAX_NODES;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * 影响关系图装配器测试
 * <p>
 * 关联文件存在时按文件到范围建边；关联文件为空时退化为变更文件到范围的星形图；
 * 旧分析没有变更文件列表时回退到 changed_file 影响范围
 *
 * @Author ByDWL
 */
class ImpactGraphAssemblerTest {

    /**
     * 有关联文件时只按关联文件建边
     */
    @Test
    void shouldBuildEdgesFromRelatedFiles() {
        ChangeAnalysis analysis = analysis();
        AffectedScope scope = scope(1001L, "backend_service", "用户服务",
                "src/main/java/com/demo/UserService.java", "direct_dependent",
                List.of("src/main/java/com/demo/UserMapper.java"));

        ImpactGraphVO graph = ImpactGraphAssembler.assemble(analysis, List.of(scope));

        Map<String, ImpactGraphNodeVO> nodes = graph.getNodes().stream()
                .collect(Collectors.toMap(ImpactGraphNodeVO::getId, node -> node));
        assertThat(nodes).containsKeys(
                "file:src/main/java/com/demo/UserService.java",
                "file:src/main/java/com/demo/UserMapper.java",
                "scope:1001");
        assertThat(nodes.get("file:src/main/java/com/demo/UserMapper.java").isChanged()).isFalse();
        assertThat(nodes.get("scope:1001").getType()).isEqualTo("backend_service");
        assertThat(graph.getEdges()).singleElement().satisfies(edge -> {
            assertThat(edge.getFrom()).isEqualTo("file:src/main/java/com/demo/UserMapper.java");
            assertThat(edge.getTo()).isEqualTo("scope:1001");
            assertThat(edge.getKind()).isEqualTo("direct_dependent");
        });
        assertThat(graph.getMeta().isStarFallback()).isFalse();
        assertThat(graph.getMeta().isTruncated()).isFalse();
        assertThat(graph.getMeta().getChangedFileCount()).isEqualTo(2);
    }

    /**
     * 星形退化边数超过上限时按上限截断并标记 truncated
     * <p>
     * 50 个变更文件 × 200 个关联文件为空的范围理论产生 10000 条边，必须收敛到边上限
     */
    @Test
    void shouldTruncateEdgesWhenStarFallbackExceedsLimit() {
        List<String> changedFiles = files(50);
        ChangeAnalysis analysis = ChangeAnalysis.builder()
                .id(3000L)
                .analysisNo("CA-20260101-0003")
                .changedFileList(AnalysisJsonAssembler.toPathsJson(changedFiles))
                .build();
        List<AffectedScope> scopes = IntStream.rangeClosed(1, 200)
                .mapToObj(index -> scope(4000L + index, "backend_service", "范围" + index,
                        "src/main/java/com/demo/Scope" + index + ".java", "direct_dependent", List.of()))
                .toList();

        ImpactGraphVO graph = ImpactGraphAssembler.assemble(analysis, scopes);

        assertThat(graph.getEdges()).hasSize(IMPACT_GRAPH_MAX_EDGES);
        assertThat(graph.getMeta().getEdgeCount()).isEqualTo(IMPACT_GRAPH_MAX_EDGES);
        assertThat(graph.getMeta().isTruncated()).isTrue();
        assertThat(graph.getMeta().isStarFallback()).isTrue();
        assertThat(graph.getMeta().getEdgeLimit()).isEqualTo(IMPACT_GRAPH_MAX_EDGES);
        assertThat(graph.getMeta().getNodeLimit()).isEqualTo(IMPACT_GRAPH_MAX_NODES);
        assertThat(graph.getMeta().getChangedFileCount()).isEqualTo(50);
        assertThat(graph.getNodes().size()).isLessThanOrEqualTo(IMPACT_GRAPH_MAX_NODES);
    }

    /**
     * 变更文件数超过节点上限时按上限截断并保留真实变更文件总数
     */
    @Test
    void shouldTruncateNodesWhenChangedFilesExceedLimit() {
        List<String> changedFiles = files(IMPACT_GRAPH_MAX_NODES + 50);
        ChangeAnalysis analysis = ChangeAnalysis.builder()
                .id(3001L)
                .analysisNo("CA-20260101-0004")
                .changedFileList(AnalysisJsonAssembler.toPathsJson(changedFiles))
                .build();

        ImpactGraphVO graph = ImpactGraphAssembler.assemble(analysis, List.of());

        assertThat(graph.getNodes()).hasSize(IMPACT_GRAPH_MAX_NODES);
        assertThat(graph.getMeta().isTruncated()).isTrue();
        assertThat(graph.getMeta().getChangedFileCount()).isEqualTo(IMPACT_GRAPH_MAX_NODES + 50);
        assertThat(graph.getEdges()).isEmpty();
    }

    /**
     * 生成指定数量的变更文件路径
     *
     * @param count 文件数量
     * @return 文件路径列表
     */
    private List<String> files(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(index -> "src/main/java/com/demo/File" + index + ".java")
                .toList();
    }

    /**
     * 关联文件为空时退化为变更文件到范围的星形图
     */
    @Test
    void shouldFallbackToStarGraphWhenRelatedFilesEmpty() {
        ChangeAnalysis analysis = analysis();
        AffectedScope scope = scope(1002L, "backend_api", "登录接口",
                "/api/auth/login", "changed_api", List.of());

        ImpactGraphVO graph = ImpactGraphAssembler.assemble(analysis, List.of(scope));

        assertThat(graph.getEdges()).hasSize(2);
        assertThat(graph.getEdges())
                .extracting(ImpactGraphEdgeVO::getTo)
                .containsOnly("scope:1002");
        assertThat(graph.getEdges())
                .extracting(ImpactGraphEdgeVO::getFrom)
                .containsExactlyInAnyOrder(
                        "file:src/main/java/com/demo/UserService.java",
                        "file:src/main/java/com/demo/UserController.java");
        assertThat(graph.getMeta().isStarFallback()).isTrue();
        assertThat(graph.getMeta().getEdgeCount()).isEqualTo(2);
    }

    /**
     * 旧分析没有变更文件列表时回退到 changed_file 影响范围
     */
    @Test
    void shouldFallbackToChangedFileScopesWhenChangedFileListMissing() {
        ChangeAnalysis analysis = ChangeAnalysis.builder()
                .id(2001L)
                .analysisNo("CA-20260101-0002")
                .build();
        AffectedScope changedFile = scope(2002L, "backend_service", "变更文件",
                "src/main/java/com/demo/OrderService.java", "changed_file", List.of());
        AffectedScope dependent = scope(2003L, "backend_api", "订单接口",
                "/api/order", "direct_dependent",
                List.of("src/main/java/com/demo/OrderService.java"));

        ImpactGraphVO graph = ImpactGraphAssembler.assemble(analysis, List.of(changedFile, dependent));

        assertThat(graph.getNodes())
                .extracting(ImpactGraphNodeVO::getId)
                .contains("file:src/main/java/com/demo/OrderService.java");
        assertThat(graph.getMeta().getChangedFileCount()).isEqualTo(1);
        assertThat(graph.getEdges()).hasSize(2);
    }

    /**
     * 构造带变更文件列表的分析
     *
     * @return 变更分析
     */
    private ChangeAnalysis analysis() {
        return ChangeAnalysis.builder()
                .id(1000L)
                .analysisNo("CA-20260101-0001")
                .changedFileList(AnalysisJsonAssembler.toPathsJson(List.of(
                        "src/main/java/com/demo/UserService.java",
                        "src/main/java/com/demo/UserController.java")))
                .build();
    }

    /**
     * 构造影响范围
     *
     * @param id           范围 ID
     * @param scopeType    范围类型
     * @param scopeName    范围名称
     * @param scopePath    范围路径
     * @param impactKind   影响类型
     * @param relatedFiles 关联文件
     * @return 影响范围
     */
    private AffectedScope scope(Long id, String scopeType, String scopeName, String scopePath,
                                String impactKind, List<String> relatedFiles) {
        return AffectedScope.builder()
                .id(id)
                .scopeType(scopeType)
                .scopeName(scopeName)
                .scopePath(scopePath)
                .impactKind(impactKind)
                .evidence("依据：" + scopeName)
                .relatedFiles(AnalysisJsonAssembler.toPathsJson(relatedFiles))
                .build();
    }
}
