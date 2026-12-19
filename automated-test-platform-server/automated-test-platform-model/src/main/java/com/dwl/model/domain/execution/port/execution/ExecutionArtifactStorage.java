package com.dwl.model.domain.execution.port.execution;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * 执行产物存储端口
 * <p>
 * 截图与录像的落盘与读取；存储键为随机 UUID，读取侧据键直连而无需鉴权上下文，
 * 具体实现负责路径穿越与扩展名白名单校验
 *
 * @Author ByDWL
 */
@Schema(description = """
        执行产物存储端口
        
        截图与录像的落盘与读取；存储键为随机 UUID，读取侧据键直连而无需鉴权上下文，
        具体实现负责路径穿越与扩展名白名单校验
        """)
public interface ExecutionArtifactStorage {

    /**
     * 存储一个产物
     *
     * @param executionId 执行记录 ID
     * @param kind        产物类型：screenshot 或 video
     * @param fileName    原始文件名（用于推导扩展名）
     * @param content     文件内容
     * @return 存储结果
     */
    StoredArtifact store(Long executionId, String kind, String fileName, byte[] content);

    /**
     * 按存储键读取产物
     *
     * @param storageKey 存储键
     * @return 产物内容
     */
    ArtifactContent load(String storageKey);

    /**
     * 清理截止时间之前写入的产物
     *
     * @param cutoff 截止时间，最后修改时间早于该时刻的产物会被删除
     * @return 删除的产物数量
     */
    int purgeOlderThan(Instant cutoff);
}
