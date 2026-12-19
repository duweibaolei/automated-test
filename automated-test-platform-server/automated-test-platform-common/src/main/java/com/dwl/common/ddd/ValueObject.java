package com.dwl.common.ddd;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * DDD 值对象标记接口
 * <p>
 * 值对象没有唯一标识，是通过属性区分值对象是不可变的 Immutable，创建后不能修改，需要
 * 修改时创建新的值对象替换。
 * <p>
 * 典型值对象：地址（Address）、金额（Money）、坐标（Coordinate）
 *
 * @Author ByDWL
 */
@Schema(description = """
        DDD 值对象标记接口
        
        值对象没有唯一标识，是通过属性区分值对象是不可变的 Immutable，创建后不能修改，需要
        修改时创建新的值对象替换。
        
        典型值对象：地址（Address）、金额（Money）、坐标（Coordinate）
        """)
public interface ValueObject extends Serializable {

    /**
     * 值对象通过所有属性值判读相等
     *
     * @param o 其他对象
     * @return 如果所有属性相等，则为 true
     */
    @Override
    boolean equals(Object o);

    /**
     * 值对象的哈希码基于所有属性
     *
     * @return 哈希码
     */
    @Override
    int hashCode();
}
