package com.dwl.model.domain.knowledge.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.DeletedStatus;
import com.dwl.common.enums.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.Objects;

/**
 * 知识库聚合根
 * <p>
 * 知识库是文档与切片的归属单元，只承载元数据；文档与切片写入由 Java 独占
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("knowledge_base")
@Schema(description = """
        知识库聚合根
        
        知识库是文档与切片的归属单元，只承载元数据；文档与切片写入由 Java 独占
        """)
public class KnowledgeBase extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 知识库编码，全局唯一
     */
    @Schema(description = "知识库编码",
            example = "test-docs")
    private String baseCode;

    /**
     * 知识库名称
     */
    @Schema(description = "知识库名称",
            example = "测试知识库")
    private String baseName;

    /**
     * 描述
     */
    @Schema(description = "描述",
            example = "登录与支付模块说明")
    private String description;

    /**
     * 工厂方法：创建知识库
     *
     * @param baseCode    知识库编码
     * @param baseName    知识库名称
     * @param description 描述
     * @return 知识库聚合根
     */
    public static KnowledgeBase create(String baseCode, String baseName, String description) {
        if (Objects.isNull(baseCode) || baseCode.isBlank() || Objects.isNull(baseName) || baseName.isBlank()) {
            throw new IllegalArgumentException("baseCode 和 baseName 不能为空");
        }
        return KnowledgeBase.builder()
                .baseCode(baseCode.trim())
                .baseName(baseName.trim())
                .description(description)
                .status(EnableStatus.ENABLED.getValue())
                .build();
    }

    /**
     * 更新名称与描述
     *
     * @param baseName    知识库名称
     * @param description 描述
     */
    public void update(String baseName, String description) {
        if (Objects.isNull(baseName) || baseName.isBlank()) {
            throw new IllegalArgumentException("baseName 不能为空");
        }
        this.baseName = baseName.trim();
        this.description = description;
    }

    /**
     * 切换启停状态
     *
     * @param status 目标状态，为空则忽略
     */
    public void changeStatus(Integer status) {
        if (Objects.isNull(status)) {
            return;
        }
        this.status = EnableStatus.isEnabled(status)
                ? EnableStatus.ENABLED.getValue()
                : EnableStatus.DISABLED.getValue();
    }

    /**
     * 逻辑删除
     */
    public void delete() {
        this.isDelete = DeletedStatus.DELETED.getValue();
    }
}
