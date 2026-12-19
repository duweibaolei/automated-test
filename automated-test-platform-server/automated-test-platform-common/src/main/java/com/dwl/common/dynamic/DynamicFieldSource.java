package com.dwl.common.dynamic;


import java.lang.annotation.*;

/**
 * 复用已有类的字段作为动态字段来源，并可按属性名排除不需要的字段。
 * <p>
 * 目标对象自身声明的普通字段优先，额外字段可直接定义在目标类中。
 *
 * @Author ByDWL
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface DynamicFieldSource {

    /**
     * 字段来源类型，通常是数据库实体或领域对象
     *
     * @return 来源类型
     */
    Class<?> value();

    /**
     * 排除的属性名，支持驼峰形式
     *
     * @return 排除字段集合
     */
    String[] exclude() default {};

    /**
     * 是否包含来源类父级的字段
     *
     * @return true 表示包含继承字段
     */
    boolean includeSuperclass() default true;
}
