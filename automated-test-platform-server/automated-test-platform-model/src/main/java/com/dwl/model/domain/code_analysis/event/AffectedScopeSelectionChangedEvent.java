package com.dwl.model.domain.code_analysis.event;

import com.dwl.common.ddd.DomainEvent;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 影响范围圈选变更事件
 * <p>
 * 人工覆盖、新增、删除或恢复自动后发布，下游据此按当前选中范围幂等重算用例关联。
 * 与完成事件不同，本事件不创建自动任务。
 *
 * @Author ByDWL
 */
@Getter
@ToString(callSuper = true)
@Schema(description = """
        影响范围圈选变更事件
        
        人工覆盖、新增、删除或恢复自动后发布，下游据此按当前选中范围幂等重算用例关联。
        与完成事件不同，本事件不创建自动任务。
        """)
public class AffectedScopeSelectionChangedEvent extends DomainEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID")
    private final Long analysisId;

    /**
     * 构造函数
     *
     * @param analysisId 分析 ID
     */
    public AffectedScopeSelectionChangedEvent(Long analysisId) {
        super();
        this.analysisId = analysisId;
    }

    /**
     * 反序列化构造函数
     *
     * @param eventId    事件唯一标识
     * @param occurredAt 事件发生时间
     * @param eventType  事件类型
     * @param analysisId 分析 ID
     */
    @JsonCreator
    public AffectedScopeSelectionChangedEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("occurredAt") LocalDateTime occurredAt,
            @JsonProperty("eventType") String eventType,
            @JsonProperty("analysisId") Long analysisId) {
        super(eventId, occurredAt, eventType);
        this.analysisId = analysisId;
    }

    /**
     * 聚合根标识
     *
     * @return 分析 ID 字符串
     */
    @Override
    public String aggregateId() {
        return Objects.isNull(analysisId) ? null : String.valueOf(analysisId);
    }
}