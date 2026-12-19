package com.dwl.service.execution.infrastructure.storage;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.execution.port.execution.ArtifactContent;
import com.dwl.model.domain.execution.port.execution.ExecutionArtifactStorage;
import com.dwl.model.domain.execution.port.execution.StoredArtifact;
import com.dwl.service.execution.config.ExecutionProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.dwl.common.constant.execution.ExecutionConstant.ARTIFACT_CONTENT_EMPTY_MESSAGE;

/**
 * 本地产物存储
 * <p>
 * 将截图与录像写入本地目录，以随机 UUID 作为存储键；读取时按白名单校验键格式并确保
 * 解析后的路径仍位于根目录之下，杜绝路径穿越
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        本地产物存储
        
        将截图与录像写入本地目录，以随机 UUID 作为存储键；读取时按白名单校验键格式并确保解析后的路径仍位于根目录之下，杜绝路径穿越
        """)
public class LocalExecutionArtifactStorage implements ExecutionArtifactStorage {

    /**
     * 存储键白名单：UUID + 允许的扩展名
     */
    private static final Pattern KEY_PATTERN = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
                    + "\\.(png|jpg|jpeg|webp|mp4|webm)$");

    /**
     * 产物类型到允许扩展名的映射
     */
    private static final Map<String, Set<String>> KIND_EXTENSIONS = Map.of(
            "screenshot", Set.of("png", "jpg", "jpeg", "webp"),
            "video", Set.of("mp4", "webm"));

    /**
     * 扩展名到内容类型的映射
     */
    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "webp", "image/webp",
            "mp4", "video/mp4",
            "webm", "video/webm");

    /**
     * 执行管控配置
     */
    private final ExecutionProperties executionProperties;

    /**
     * 存储一个产物
     *
     * @param executionId 执行记录 ID
     * @param kind        产物类型
     * @param fileName    原始文件名
     * @param content     文件内容
     * @return 存储结果
     */
    @Override
    public StoredArtifact store(Long executionId, String kind, String fileName, byte[] content) {
        if (Objects.isNull(content) || content.length == 0) {
            throw new BusinessException(ErrorCode.EXECUTION_ARTIFACT_INVALID, ARTIFACT_CONTENT_EMPTY_MESSAGE);
        }
        String normalizedKind = Objects.isNull(kind) ? "" : kind.trim().toLowerCase(Locale.ROOT);
        Set<String> allowed = KIND_EXTENSIONS.get(normalizedKind);
        if (Objects.isNull(allowed)) {
            throw new BusinessException(ErrorCode.EXECUTION_ARTIFACT_INVALID, "不支持的产物类型：" + kind);
        }
        String extension = extensionOf(fileName, normalizedKind);
        if (!allowed.contains(extension)) {
            throw new BusinessException(ErrorCode.EXECUTION_ARTIFACT_INVALID,
                    "产物扩展名不允许：" + extension);
        }

        String storageKey = UUID.randomUUID() + "." + extension;
        Path directory = rootPath().resolve(storageKey.substring(0, 2));
        Path target = directory.resolve(storageKey).normalize();
        try {
            Files.createDirectories(directory);
            Files.write(target, content, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            log.error("执行产物落盘失败：executionId={}, kind={}, storageKey={}",
                    executionId, normalizedKind, storageKey, e);
            throw new BusinessException(ErrorCode.EXECUTION_ARTIFACT_INVALID, "产物落盘失败", e);
        }
        log.info("执行产物已存储：executionId={}, kind={}, storageKey={}, size={}",
                executionId, normalizedKind, storageKey, content.length);
        return new StoredArtifact(storageKey, publicUrlOf(storageKey));
    }

    /**
     * 按存储键读取产物
     *
     * @param storageKey 存储键
     * @return 产物内容
     */
    @Override
    public ArtifactContent load(String storageKey) {
        if (Objects.isNull(storageKey) || !KEY_PATTERN.matcher(storageKey).matches()) {
            throw new BusinessException(ErrorCode.EXECUTION_ARTIFACT_INVALID, "产物键非法");
        }
        Path rootPath = rootPath();
        Path target = rootPath.resolve(storageKey.substring(0, 2)).resolve(storageKey).normalize();
        if (!target.startsWith(rootPath) || !Files.isRegularFile(target)) {
            throw new BusinessException(ErrorCode.EXECUTION_ARTIFACT_INVALID, "产物不存在");
        }
        String extension = storageKey.substring(storageKey.lastIndexOf('.') + 1)
                .toLowerCase(Locale.ROOT);
        return new ArtifactContent(target, CONTENT_TYPES.getOrDefault(extension, "application/octet-stream"));
    }

    /**
     * 清理截止时间之前写入的产物
     * <p>
     * 只扫描两级目录中符合存储键白名单的文件，按最后修改时间判定；单个文件删除失败只记录日志
     *
     * @param cutoff 截止时间
     * @return 删除的产物数量
     */
    @Override
    public int purgeOlderThan(Instant cutoff) {
        Path rootPath = rootPath();
        if (!Files.isDirectory(rootPath)) {
            return 0;
        }
        long cutoffMillis = cutoff.toEpochMilli();
        int purged = 0;
        try (Stream<Path> buckets = Files.list(rootPath)) {
            for (Path bucket : buckets.filter(Files::isDirectory).toList()) {
                purged += purgeBucket(bucket, cutoffMillis);
            }
        } catch (IOException e) {
            log.warn("执行产物清理扫描失败：root={}, reason={}", rootPath, e.getMessage());
        }
        return purged;
    }

    /**
     * 清理单个分桶目录下过期的产物文件
     *
     * @param bucket       分桶目录
     * @param cutoffMillis 截止时间毫秒
     * @return 删除数量
     */
    private int purgeBucket(Path bucket, long cutoffMillis) {
        int purged = 0;
        try (Stream<Path> files = Files.list(bucket)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                if (!KEY_PATTERN.matcher(file.getFileName().toString()).matches()) {
                    continue;
                }
                try {
                    if (Files.getLastModifiedTime(file).toMillis() < cutoffMillis) {
                        Files.deleteIfExists(file);
                        purged++;
                    }
                } catch (IOException e) {
                    log.warn("执行产物删除失败：file={}, reason={}", file, e.getMessage());
                }
            }
        } catch (IOException e) {
            log.warn("执行产物分桶扫描失败：bucket={}, reason={}", bucket, e.getMessage());
        }
        return purged;
    }

    /**
     * 解析存储根目录
     *
     * @return 绝对且规范化后的根目录
     */
    private Path rootPath() {
        return Paths.get(executionProperties.getArtifact().getRoot()).toAbsolutePath().normalize();
    }

    /**
     * 构造产物公共访问地址
     *
     * @param storageKey 存储键
     * @return 公共地址
     */
    private String publicUrlOf(String storageKey) {
        String publicBaseUrl = executionProperties.getArtifact().getPublicBaseUrl();
        String base = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        return base.endsWith("=") ? base + storageKey : base + "/" + storageKey;
    }

    /**
     * 推导文件扩展名
     *
     * @param fileName 文件名
     * @param kind     产物类型
     * @return 小写扩展名
     */
    private String extensionOf(String fileName, String kind) {
        int dot = Objects.isNull(fileName) ? -1 : fileName.lastIndexOf('.');
        if (dot >= 0 && dot < fileName.length() - 1) {
            return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        return "screenshot".equals(kind) ? "png" : "webm";
    }
}
