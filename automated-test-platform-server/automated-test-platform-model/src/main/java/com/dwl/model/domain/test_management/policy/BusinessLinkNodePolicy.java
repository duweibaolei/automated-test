package com.dwl.model.domain.test_management.policy;

import com.dwl.common.enums.code_analysis.CodeAnalysisScopeType;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.test_management.entity.LinkNode;
import com.dwl.model.domain.test_management.port.AffectedScopeSnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.LINK_FILE_EXTENSIONS;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.LINK_MAX_IDENTIFIER_LENGTH;
import static com.dwl.common.util.path.PathUtils.normalizeSeparators;
import static com.dwl.common.util.text.TextUtils.truncate;

/**
 * 业务链路节点生成策略
 * <p>
 * 按影响范围快照生成链路节点：scope_path 归一化为节点标识，节点类型沿用影响范围类型，
 * 以「节点类型 + 节点标识」为键去重，未识别的范围类型跳过；手工重建与自动生成共用本策略
 *
 * @Author ByDWL
 */
public final class BusinessLinkNodePolicy {

    /**
     * 私有构造函数，防止实例化
     */
    private BusinessLinkNodePolicy() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 把影响范围快照转换为链路节点
     *
     * @param linkId 链路 ID，创建前可为空
     * @param scopes 影响范围快照
     * @return 去重后的节点列表
     */
    public static List<LinkNode> buildNodes(Long linkId, List<AffectedScopeSnapshot> scopes) {
        List<LinkNode> nodes = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        int order = 1;
        if (Objects.isNull(scopes)) {
            return nodes;
        }
        for (AffectedScopeSnapshot scope : scopes) {
            if (Objects.isNull(scope) || Objects.isNull(CodeAnalysisScopeType.fromCode(scope.scopeType()))) {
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
    private static String normalizeIdentifier(String scopePath) {
        if (!StringUtils.isNotNull(scopePath)) {
            return null;
        }
        String value = normalizeSeparators(scopePath.trim());
        while (value.startsWith("./")) {
            value = value.substring(2);
        }
        value = stripVersionPrefix(value);
        value = stripFileExtension(value);
        return truncate(value, LINK_MAX_IDENTIFIER_LENGTH);
    }

    /**
     * 去掉版本目录前缀，例如 v1/、v1.2/
     *
     * @param value 路径
     * @return 去前缀后的路径
     */
    private static String stripVersionPrefix(String value) {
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
    private static String stripFileExtension(String value) {
        int slash = value.lastIndexOf('/');
        int dot = value.lastIndexOf('.');
        if (dot <= slash || dot == value.length() - 1) {
            return value;
        }
        String extension = value.substring(dot + 1).toLowerCase();
        if (!LINK_FILE_EXTENSIONS.contains(extension)) {
            return value;
        }
        return value.substring(0, dot);
    }
}
