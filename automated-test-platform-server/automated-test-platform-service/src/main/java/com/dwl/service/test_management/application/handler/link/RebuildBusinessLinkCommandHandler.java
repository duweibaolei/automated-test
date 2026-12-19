package com.dwl.service.test_management.application.handler.link;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.code_analysis.CodeAnalysisScopeType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import com.dwl.model.domain.test_management.entity.LinkNode;
import com.dwl.model.domain.test_management.port.AffectedScopeQueryPort;
import com.dwl.model.domain.test_management.port.AffectedScopeSnapshot;
import com.dwl.model.domain.test_management.repository.BusinessLinkRepository;
import com.dwl.service.test_management.application.command.link.RebuildBusinessLinkCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static com.dwl.common.util.path.PathUtils.normalizeSeparators;
import static com.dwl.common.util.text.TextUtils.truncate;

/**
 * 重建业务链路命令处理器
 * <p>
 * 按变更分析的影响范围重建链路节点：scope_path 归一化为节点标识，节点类型沿用影响范围类型，
 * 以「节点类型 + 节点标识」为键同步，未识别的范围类型只告警跳过
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        重建业务链路命令处理器
        
        按变更分析的影响范围重建链路节点：scope_path 归一化为节点标识，节点类型沿用影响范围类型，以「节点类型 + 节点标识」为键同步，未识别的范围类型只告警跳过
        """)
public class RebuildBusinessLinkCommandHandler {

    /**
     * 节点标识最大长度，与 link_node.node_identifier 保持一致
     */
    private static final int MAX_IDENTIFIER_LENGTH = 512;

    /**
     * 归一化时需要去掉的文件扩展名
     */
    private static final Set<String> FILE_EXTENSIONS = Set.of(
            "java", "kt", "ts", "tsx", "js", "jsx", "vue", "sql", "xml", "yml", "yaml",
            "properties", "py", "go", "c", "h", "cpp", "hpp", "json", "md");

    private final BusinessLinkRepository businessLinkRepository;

    private final AffectedScopeQueryPort affectedScopeQueryPort;

    /**
     * 处理重建业务链路命令
     *
     * @param command 重建命令
     * @return 同步后的节点数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int handle(RebuildBusinessLinkCommand command) {
        if (Objects.isNull(command) || Objects.isNull(command.getLinkId()) || Objects.isNull(command.getAnalysisId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
        BusinessLink businessLink = businessLinkRepository.findById(command.getLinkId());
        if (Objects.isNull(businessLink)) {
            throw new BusinessException(ErrorCode.BUSINESS_LINK_NOT_FOUND);
        }

        List<AffectedScopeSnapshot> scopes = affectedScopeQueryPort.findScopeSnapshots(command.getAnalysisId());
        List<LinkNode> nodes = buildNodes(businessLink.getId(), scopes);
        if (nodes.isEmpty()) {
            log.warn("跳过业务链路重建：没有可用的受影响范围，linkId={}，analysisId={}",
                    businessLink.getId(), command.getAnalysisId());
            return 0;
        }
        businessLinkRepository.replaceNodes(businessLink.getId(), nodes);
        log.info("业务链路重建完成：linkId={}，analysisId={}，nodes={}",
                businessLink.getId(), command.getAnalysisId(), nodes.size());
        return nodes.size();
    }

    /**
     * 把影响范围快照转换为链路节点
     *
     * @param linkId 链路 ID
     * @param scopes 影响范围快照
     * @return 去重后的节点列表
     */
    private List<LinkNode> buildNodes(Long linkId, List<AffectedScopeSnapshot> scopes) {
        List<LinkNode> nodes = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        int order = 1;
        for (AffectedScopeSnapshot scope : scopes) {
            if (Objects.isNull(scope) || Objects.isNull(CodeAnalysisScopeType.fromCode(scope.scopeType()))) {
                log.warn("跳过业务链路重建：未知的范围类型，linkId={}，scopeType={}",
                        linkId, Objects.isNull(scope) ? null : scope.scopeType());
                continue;
            }
            String identifier = normalizeIdentifier(scope.scopePath());
            if (!StringUtils.isNotNull(identifier)) {
                continue;
            }
            String key = scope.scopeType() + "|" + identifier;
            if (!keys.add(key)) {
                continue;
            }
            String nodeName = StringUtils.isNotNull(scope.scopeName()) ? scope.scopeName() : identifier;
            nodes.add(LinkNode.builder()
                    .linkId(linkId)
                    .nodeOrder(order++)
                    .nodeType(scope.scopeType())
                    .nodeName(nodeName)
                    .nodeIdentifier(identifier)
                    .build());
        }
        return nodes;
    }

    /**
     * 归一化节点标识：统一分隔符、去版本目录前缀、去文件扩展名
     *
     * @param scopePath 原始范围路径
     * @return 归一化标识
     */
    private String normalizeIdentifier(String scopePath) {
        if (!StringUtils.isNotNull(scopePath)) {
            return null;
        }
        String value = normalizeSeparators(scopePath.trim());
        while (value.startsWith("./")) {
            value = value.substring(2);
        }
        value = stripVersionPrefix(value);
        value = stripFileExtension(value);
        return truncate(value, MAX_IDENTIFIER_LENGTH);
    }

    /**
     * 去掉版本目录前缀，例如 v1/、v1.2/
     *
     * @param value 路径
     * @return 去前缀后的路径
     */
    private String stripVersionPrefix(String value) {
        String result = value;
        while (true) {
            int slash = result.indexOf('/');
            if (slash <= 0) {
                return result;
            }
            String firstSegment = result.substring(0, slash);
            if (!firstSegment.matches("v\\d+(\\.\\d+)*")) {
                return result;
            }
            result = result.substring(slash + 1);
        }
    }

    /**
     * 去掉已知文件扩展名
     *
     * @param value 路径
     * @return 去扩展名后的路径
     */
    private String stripFileExtension(String value) {
        int slash = value.lastIndexOf('/');
        int dot = value.lastIndexOf('.');
        if (dot <= slash || dot == value.length() - 1) {
            return value;
        }
        String extension = value.substring(dot + 1).toLowerCase();
        if (!FILE_EXTENSIONS.contains(extension)) {
            return value;
        }
        return value.substring(0, dot);
    }
}
