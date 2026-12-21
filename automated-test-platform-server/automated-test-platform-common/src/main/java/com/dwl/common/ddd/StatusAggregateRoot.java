package com.dwl.common.ddd;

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
public abstract class StatusAggregateRoot<ID extends Serializable>
        extends AggregateRoot<ID> implements StatusEnabled {

    /**
     * 状态：1-启用、0-禁用
     */
    protected Integer status;
}