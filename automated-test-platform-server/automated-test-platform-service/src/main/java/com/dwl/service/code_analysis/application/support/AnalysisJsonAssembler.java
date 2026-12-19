package com.dwl.service.code_analysis.application.support;

import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/**
 * 分析路径 JSON 装配器
 * <p>
 * 统一处理变更文件列表与影响范围关联文件的 JSON 编解码，
 * 写入侧过滤空白并去重，读取侧解析失败按空列表处理
 *
 * @Author ByDWL
 */
@Slf4j
@Schema(description = """
        分析路径 JSON 装配器
        
        统一处理变更文件列表与影响范围关联文件的 JSON 编解码，
        写入侧过滤空白并去重，读取侧解析失败按空列表处理
        """)
public final class AnalysisJsonAssembler {

    private AnalysisJsonAssembler() {
    }

    /**
     * 路径列表序列化为 JSON
     *
     * @param paths 路径列表
     * @return JSON 字符串，空列表返回 null
     */
    public static String toPathsJson(List<String> paths) {
        if (Objects.isNull(paths) || paths.isEmpty()) {
            return null;
        }
        List<String> normalized = paths.stream()
                .filter(StringUtils::isNotNull)
                .map(String::trim)
                .filter(path -> !path.isEmpty())
                .distinct()
                .toList();
        if (normalized.isEmpty()) {
            return null;
        }
        try {
            return JsonUtils.lenientMapper().writeValueAsString(normalized);
        } catch (Exception exception) {
            log.warn("序列化分析路径列表失败，将按空列表处理", exception);
            return null;
        }
    }

    /**
     * 解析路径列表 JSON
     *
     * @param pathsJson 路径列表 JSON
     * @return 去重后的路径列表，解析失败返回空列表
     */
    public static List<String> parsePaths(String pathsJson) {
        if (!StringUtils.isNotNull(pathsJson)) {
            return Collections.emptyList();
        }
        try {
            List<String> paths = JsonUtils.lenientMapper().readValue(pathsJson,
                    new TypeReference<List<String>>() {
                    });
            if (Objects.isNull(paths)) {
                return Collections.emptyList();
            }
            return List.copyOf(new LinkedHashSet<>(paths.stream()
                    .filter(StringUtils::isNotNull)
                    .map(String::trim)
                    .filter(path -> !path.isEmpty())
                    .toList()));
        } catch (Exception exception) {
            log.warn("解析已持久化的分析路径列表失败，回退为空列表", exception);
            return Collections.emptyList();
        }
    }
}
