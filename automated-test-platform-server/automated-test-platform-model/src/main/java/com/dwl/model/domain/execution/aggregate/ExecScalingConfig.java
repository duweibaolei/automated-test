package com.dwl.model.domain.execution.aggregate;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.constant.execution.ExecutionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 执行节点弹性伸缩配置
 * <p>
 * 单行配置 (主键固定为 1)，只维护最小/最大实例数；实例数需满足
 * 0 &lt；= 最小 &lt；= 最大 &lt；= 100
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("exec_scaling_config")
@Schema(description = """
        执行节点弹性伸缩配置
        
        单行配置 (主键固定为 1)，只维护最小/最大实例数；实例数需满足
        0 &lt；= 最小 &lt；= 最大 &lt；= 100
        """)
public class ExecScalingConfig implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 配置 ID，固定为 1
     */
    @TableId(value = "id", type = IdType.INPUT)
    @Schema(description = "配置 ID，固定为 1",
            example = "1")
    private Long id;

    /**
     * 最小实例数
     */
    @Schema(description = "最小实例数",
            example = "1")
    private Integer minInstances;

    /**
     * 最大实例数
     */
    @Schema(description = "最大实例数",
            example = "5")
    private Integer maxInstances;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 默认配置：最小 1，最大 5
     *
     * @return 默认配置
     */
    public static ExecScalingConfig defaults() {
        return ExecScalingConfig.builder()
                .id(ExecutionConstant.SCALING_CONFIG_SINGLETON_ID)
                .minInstances(1)
                .maxInstances(5)
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 更新实例数配置
     * <p>
     * 校验 0 &lt；= 最小 &lt；= 最大 &lt；= 100，非法参数抛 400
     *
     * @param minInstances 最小实例数
     * @param maxInstances 最大实例数
     */
    public void update(Integer minInstances, Integer maxInstances) {
        if (Objects.isNull(minInstances) || Objects.isNull(maxInstances)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "最小/最大实例数不能为空");
        }
        if (minInstances < 0 || maxInstances > ExecutionConstant.MAX_INSTANCES_LIMIT || minInstances > maxInstances) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "实例数需满足 0 <= 最小 <= 最大 <= " + ExecutionConstant.MAX_INSTANCES_LIMIT);
        }
        this.id = Objects.isNull(this.id) ? ExecutionConstant.SCALING_CONFIG_SINGLETON_ID : this.id;
        this.minInstances = minInstances;
        this.maxInstances = maxInstances;
        this.updatedAt = LocalDateTime.now();
    }
}
