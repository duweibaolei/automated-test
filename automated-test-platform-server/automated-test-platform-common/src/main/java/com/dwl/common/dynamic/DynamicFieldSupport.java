package com.dwl.common.dynamic;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 动态字段对象基类
 * <p>
 * 为对象提供统一的按名读写能力，已声明的普通字段和注解字段组中的字段均可通过
 * {@link #get(String)}、{@link #set(String, Object)} 访问。
 *
 * @Author ByDWL
 */
@SuperBuilder
@NoArgsConstructor
@Schema(description = """
        动态字段对象基类
        
        为对象提供统一的按名读写能力，已声明的普通字段和注解字段组中的字段均可通过
        {@link #get(String)}、{@link #set(String, Object)} 访问。
        """)
public abstract class DynamicFieldSupport implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 动态字段值容器，不参与 MyBatis 列映射
     */
    @JsonIgnore
    @TableField(exist = false)
    private final Map<String, Object> dynamicValues = new LinkedHashMap<>();

    /**
     * 按属性名读取字段值
     *
     * @param name 属性名，支持下划线形式
     * @return 字段值
     */
    public Object get(String name) {
        return DynamicFields.get(this, name);
    }

    /**
     * 按属性名读取并转换字段值
     *
     * @param name 属性名
     * @param type 目标类型
     * @param <T>  目标类型
     * @return 转换后的字段值
     */
    public <T> T get(String name, Class<T> type) {
        return DynamicFields.get(this, name, type);
    }

    /**
     * 通过 getter 方法引用读取字段，属性名和类型由方法引用解析
     *
     * @param getter getter 方法引用，如 {@code AuditLog::getResult}
     * @param <T>    方法引用所属对象类型
     * @param <R>    字段返回类型
     * @return 字段值
     */
    @SuppressWarnings("unchecked")
    public <T, R> R get(SFunction<T, R> getter) {
        return DynamicFields.get((T) this, getter);
    }

    /**
     * 按属性名写入字段值
     *
     * @param name  属性名，支持下划线形式
     * @param value 字段值
     */
    public void set(String name, Object value) {
        DynamicFields.set(this, name, value);
    }

    /**
     * 通过 getter 方法引用写入字段，属性名和类型由方法引用解析
     *
     * @param getter getter 方法引用，如 {@code AuditLog::getResult}
     * @param value  字段值
     * @param <T>    方法引用所属对象类型
     * @param <R>    字段类型
     */
    @SuppressWarnings("unchecked")
    public <T, R> void set(SFunction<T, R> getter, R value) {
        DynamicFields.set((T) this, getter, value);
    }

    /**
     * 以扁平 Map 输出动态字段，供 Jackson 序列化
     *
     * @return 动态字段值
     */
    @JsonAnyGetter
    public Map<String, Object> dynamicValues() {
        return DynamicFields.dynamicValues(this);
    }

    /**
     * 提供给反射工具的内部值容器
     *
     * @return 动态字段 Map
     */
    Map<String, Object> valueStore() {
        return dynamicValues;
    }

    /**
     * 接收 JSON 中的未声明属性，并写入对应动态字段
     *
     * @param name  属性名
     * @param value 属性值
     */
    @JsonAnySetter
    public void setDynamicValue(String name, Object value) {
        set(name, value);
    }
}
