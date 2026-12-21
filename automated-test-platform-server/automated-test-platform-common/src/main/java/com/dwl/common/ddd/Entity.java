package com.dwl.common.ddd;

import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.common.enums.DeletedStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * DDD 实体基类
 * <p>
 * 所有有唯一标识的领域对象的基类，实体通过 ID 区分，即使其他属性相同，ID 不一致就是不同的实体。
 *
 * @Author ByDWL
 */
@ToString
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public abstract class Entity<ID extends Serializable> extends DynamicFieldSupport implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID
     */
    protected ID id;

    /**
     * 创建时间
     */
    protected LocalDateTime createdAt;

    /**
     * 更新时间
     */
    protected LocalDateTime updatedAt;

    /**
     * 逻辑删除标识
     */
    protected Integer isDelete;

    /**
     * 逻辑删除实体
     */
    public void delete() {
        this.isDelete = DeletedStatus.DELETED.getValue();
    }
}