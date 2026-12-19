package com.dwl.service.code_analysis.application.assembler.impactgraph;

import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.service.code_analysis.application.support.AnalysisJsonAssembler;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphEdgeVO;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphMetaVO;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphNodeVO;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.*;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.*;

/**
 * 影响关系图装配器
 * <p>
 * 以变更文件为起点、影响范围为终点组装有向图：
 * 优先使用影响范围落库的关联文件，关联文件为空时退化为全部变更文件到该范围的星形边；
 * 变更文件列表优先读取分析落库结果，旧分析回退到 changed_file 影响范围；
 * 节点与边分别受 {@code IMPACT_GRAPH_MAX_NODES} 与 {@code IMPACT_GRAPH_MAX_EDGES} 约束，
 * 超出后截断并在 meta 中标记 truncated
 *
 * @Author ByDWL
 */
@Schema(description = """
        影响关系图装配器
        
        以变更文件为起点、影响范围为终点组装有向图：
        优先使用影响范围落库的关联文件，关联文件为空时退化为全部变更文件到该范围的星形边；
        变更文件列表优先读取分析落库结果，旧分析回退到 changed_file 影响范围；
        节点与边分别受 IMPACT_GRAPH_MAX_NODES 与 IMPACT_GRAPH_MAX_EDGES 约束，超出后截断并在 meta 中标记 truncated
        """)
public final class ImpactGraphAssembler {

    /**
     * 文件节点类型
     */
    private static final String NODE_TYPE_FILE = "file";

    /**
     * 文件节点 ID 前缀
     */
    private static final String FILE_NODE_ID_PREFIX = "file:";

    /**
     * 范围节点 ID 前缀
     */
    private static final String SCOPE_NODE_ID_PREFIX = "scope:";

    private ImpactGraphAssembler() {
    }

    /**
     * 组装影响关系图
     *
     * @param analysis 变更分析
     * @param scopes   影响范围列表
     * @return 影响关系图
     */
    public static ImpactGraphVO assemble(ChangeAnalysis analysis, List<AffectedScope> scopes) {
        List<AffectedScope> safeScopes = Objects.isNull(scopes) ? List.of() : scopes;
        List<String> changedFiles = resolveChangedFiles(analysis, safeScopes);
        Set<String> changedFileSet = new LinkedHashSet<>(changedFiles);
        Map<String, ImpactGraphNodeVO> nodes = new LinkedHashMap<>();
        boolean nodeTruncated = addChangedFileNodes(changedFiles, nodes);
        EdgeAssembly edgeAssembly = buildEdges(safeScopes, changedFiles, changedFileSet, nodes);
        return ImpactGraphVO.builder()
                .nodes(List.copyOf(nodes.values()))
                .edges(edgeAssembly.edges())
                .meta(ImpactGraphMetaVO.builder()
                        .analysisId(String.valueOf(analysis.getId()))
                        .analysisNo(analysis.getAnalysisNo())
                        .nodeCount(nodes.size())
                        .edgeCount(edgeAssembly.edges().size())
                        .changedFileCount(changedFiles.size())
                        .scopeCount(safeScopes.size())
                        .starFallback(edgeAssembly.starFallback())
                        .truncated(nodeTruncated || edgeAssembly.truncated())
                        .nodeLimit(IMPACT_GRAPH_MAX_NODES)
                        .edgeLimit(IMPACT_GRAPH_MAX_EDGES)
                        .build())
                .build();
    }

    /**
     * 添加变更文件节点
     * <p>
     * 节点数达到上限后停止添加，超出部分不计入图但保留在 meta 的变更文件总数中
     *
     * @param changedFiles 变更文件列表
     * @param nodes        节点容器，按 ID 去重
     * @return 是否因节点上限被截断
     */
    private static boolean addChangedFileNodes(List<String> changedFiles, Map<String, ImpactGraphNodeVO> nodes) {
        for (String changedFile : changedFiles) {
            String nodeId = fileNodeId(changedFile);
            if (!nodes.containsKey(nodeId)) {
                if (nodes.size() >= IMPACT_GRAPH_MAX_NODES) {
                    return true;
                }
                nodes.put(nodeId, fileNode(changedFile, true));
            }
        }
        return false;
    }

    /**
     * 按影响范围构建边与节点
     * <p>
     * 关联文件为空时使用全部变更文件建边，形成变更文件到范围的星形图；
     * 节点与边分别受上限约束，任一达上限即停止并置截断标记，避免大改动生成数万条边
     *
     * @param scopes         影响范围列表
     * @param changedFiles   变更文件列表
     * @param changedFileSet 变更文件集合
     * @param nodes          节点容器，按 ID 去重
     * @return 边列表、星形退化标记与截断标记
     */
    private static EdgeAssembly buildEdges(List<AffectedScope> scopes, List<String> changedFiles,
                                           Set<String> changedFileSet,
                                           Map<String, ImpactGraphNodeVO> nodes) {
        List<ImpactGraphEdgeVO> edges = new ArrayList<>();
        boolean starFallback = false;
        boolean truncated = false;
        for (AffectedScope scope : scopes) {
            if (Objects.isNull(scope) || Objects.isNull(scope.getId())) {
                continue;
            }
            String scopeNodeId = SCOPE_NODE_ID_PREFIX + scope.getId();
            if (!nodes.containsKey(scopeNodeId)) {
                if (nodes.size() >= IMPACT_GRAPH_MAX_NODES) {
                    truncated = true;
                    break;
                }
                nodes.put(scopeNodeId, scopeNode(scope));
            }
            List<String> relatedFiles = AnalysisJsonAssembler.parsePaths(scope.getRelatedFiles());
            if (relatedFiles.isEmpty()) {
                starFallback = true;
                relatedFiles = changedFiles;
            }
            if (addScopeEdges(scope, relatedFiles, changedFileSet, nodes, edges)) {
                truncated = true;
                break;
            }
        }
        return new EdgeAssembly(List.copyOf(edges), starFallback, truncated);
    }

    /**
     * 为单个影响范围添加边
     *
     * @param scope          影响范围
     * @param relatedFiles   关联文件列表
     * @param changedFileSet 变更文件集合
     * @param nodes          节点容器，按 ID 去重
     * @param edges          边容器
     * @return 是否因节点或边上限被截断
     */
    private static boolean addScopeEdges(AffectedScope scope, List<String> relatedFiles, Set<String> changedFileSet,
                                         Map<String, ImpactGraphNodeVO> nodes, List<ImpactGraphEdgeVO> edges) {
        String scopeNodeId = SCOPE_NODE_ID_PREFIX + scope.getId();
        for (String relatedFile : relatedFiles) {
            if (edges.size() >= IMPACT_GRAPH_MAX_EDGES) {
                return true;
            }
            String fileNodeId = fileNodeId(relatedFile);
            if (!nodes.containsKey(fileNodeId)) {
                if (nodes.size() >= IMPACT_GRAPH_MAX_NODES) {
                    return true;
                }
                nodes.put(fileNodeId, fileNode(relatedFile, changedFileSet.contains(relatedFile)));
            }
            edges.add(ImpactGraphEdgeVO.builder()
                    .from(fileNodeId)
                    .to(scopeNodeId)
                    .kind(impactKind(scope.getImpactKind()))
                    .evidence(scope.getEvidence())
                    .build());
        }
        return false;
    }

    /**
     * 解析变更文件列表
     * <p>
     * 优先读取分析落库的变更文件列表，旧分析为空时回退到 changed_file 影响范围
     *
     * @param analysis 变更分析
     * @param scopes   影响范围列表
     * @return 去重后的变更文件路径
     */
    private static List<String> resolveChangedFiles(ChangeAnalysis analysis, List<AffectedScope> scopes) {
        List<String> persisted = AnalysisJsonAssembler.parsePaths(analysis.getChangedFileList());
        if (!persisted.isEmpty()) {
            return persisted;
        }
        return scopes.stream()
                .filter(Objects::nonNull)
                .filter(scope -> IMPACT_KIND_CHANGED_FILE.equals(scope.getImpactKind()))
                .map(AffectedScope::getScopePath)
                .filter(StringUtils::isNotNull)
                .map(String::trim)
                .distinct()
                .toList();
    }

    /**
     * 构造文件节点
     *
     * @param path    文件路径
     * @param changed 是否为变更文件
     * @return 文件节点
     */
    private static ImpactGraphNodeVO fileNode(String path, boolean changed) {
        return ImpactGraphNodeVO.builder()
                .id(fileNodeId(path))
                .type(NODE_TYPE_FILE)
                .name(fileName(path))
                .path(path)
                .changed(changed)
                .build();
    }

    /**
     * 构造影响范围节点
     *
     * @param scope 影响范围
     * @return 范围节点
     */
    private static ImpactGraphNodeVO scopeNode(AffectedScope scope) {
        return ImpactGraphNodeVO.builder()
                .id(SCOPE_NODE_ID_PREFIX + scope.getId())
                .type(scope.getScopeType())
                .name(scope.getScopeName())
                .path(scope.getScopePath())
                .changed(IMPACT_KIND_CHANGED_FILE.equals(scope.getImpactKind()))
                .build();
    }

    /**
     * 取文件名作为节点展示名称
     *
     * @param path 文件路径
     * @return 文件名
     */
    private static String fileName(String path) {
        int separator = path.lastIndexOf('/');
        return separator >= 0 && separator < path.length() - 1
                ? path.substring(separator + 1) : path;
    }

    /**
     * 归一化边类型
     *
     * @param impactKind 影响类型
     * @return 边类型
     */
    private static String impactKind(String impactKind) {
        return StringUtils.isNotNull(impactKind) ? impactKind.trim() : IMPACT_KIND_UNKNOWN;
    }

    /**
     * 文件节点 ID
     *
     * @param path 文件路径
     * @return 节点 ID
     */
    private static String fileNodeId(String path) {
        return FILE_NODE_ID_PREFIX + path;
    }

    /**
     * 边组装结果
     *
     * @param edges        边列表
     * @param starFallback 是否退化为星形图
     * @param truncated    是否因节点或边上限被截断
     */
    private record EdgeAssembly(List<ImpactGraphEdgeVO> edges, boolean starFallback, boolean truncated) {
    }
}
