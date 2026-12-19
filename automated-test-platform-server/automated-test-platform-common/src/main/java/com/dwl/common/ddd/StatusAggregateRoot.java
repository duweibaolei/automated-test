package com.dwl.common.ddd;

import com.dwl.common.enums.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;

/**
 * 带启停状态的聚合根基类
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "带启停状态的聚合根基类")
public abstract class StatusAggregateRoot<ID extends Serializable>
        extends AggregateRoot<ID> implements StatusEnabled {

    /**
     * 状态：1-启用、0-禁用
     */
    @Schema(description = "状态：1-启用、0-禁用",
            example = "1",
            implementation = EnableStatus.class)
    protected Integer status;
}
