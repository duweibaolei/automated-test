package com.dwl.model.domain.execution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 执行结果受理失败记录
 * <p>
 * 结果消息进入死信时记录一条元数据，供排查与后续重放使用；只保存失败摘要，
 * 不保存原始报文，避免大报文进入业务库
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("execution_result_failure")
@Schema(description = """
        执行结果受理失败记录
        
        结果消息进入死信时记录一条元数据，供排查与后续重放使用；只保存失败摘要，不保存原始报文，避免大报文进入业务库
        """)
public class ExecutionResultFailure extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID，解析失败或缺失时为空
     */
    @Schema(description = "执行记录 ID",
            example = "1")
    private Long executionId;

    /**
     * 消息事件 ID，优先取消息 ID，缺失时由消费端生成
     */
    @Schema(description = "消息事件 ID",
            example = "6f1f0f5c8f7d4c0e9a1b2c3d4e5f6071")
    private String eventId;

    /**
     * 失败异常的类名
     */
    @Schema(description = "失败异常的类名",
            example = "org.springframework.dao.QueryTimeoutException")
    private String errorClass;

    /**
     * 失败摘要，超长时截断
     */
    @Schema(description = "失败摘要，超长时截断",
            example = "Statement cancelled due to timeout")
    private String errorSummary;

    /**
     * 本次消息已投递的次数，首投为 1
     */
    @Schema(description = "本次消息已投递的次数，首投为 1",
            example = "4")
    private Integer attempt;

    /**
     * 创建受理失败记录
     *
     * @param executionId  执行记录 ID
     * @param eventId      消息事件 ID
     * @param errorClass   失败异常的类名
     * @param errorSummary 失败摘要
     * @param attempt      已投递次数
     * @return 受理失败记录
     */
    public static ExecutionResultFailure create(Long executionId, String eventId, String errorClass,
                                                String errorSummary, Integer attempt) {
        return ExecutionResultFailure.builder()
                .executionId(executionId)
                .eventId(eventId)
                .errorClass(errorClass)
                .errorSummary(errorSummary)
                .attempt(attempt)
                .build();
    }
}
