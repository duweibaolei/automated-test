package com.dwl.common.dynamic;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.dwl.common.dynamic.DynamicFieldAccessorRegistry.FieldAccessor;
import com.dwl.common.dynamic.DynamicFieldAccessorRegistry.TypedField;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 动态字段反射工具。
 * <p>
 * 统一缓存普通字段与注解字段组元数据，并提供按名称读写、类型转换、Map 转换和对象复制能力。
 *
 * @Author ByDWL
 */
public final class DynamicFields {

    private DynamicFields() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 读取字段值，属性名支持驼峰和下划线形式
     *
     * @param target 目标对象
     * @param name   属性名
     * @return 字段值
     */
    public static Object get(Object target, String name) {
        FieldAccessor accessor = DynamicFieldAccessorRegistry.requireAccessor(target.getClass(), name);
        return DynamicFieldAccessorRegistry.read(target, accessor);
    }

    /**
     * 读取并转换字段值
     *
     * @param target 目标对象
     * @param name   属性名
     * @param type   目标类型
     * @param <T>    目标类型
     * @return 转换后的字段值
     */
    public static <T> T get(Object target, String name, Class<T> type) {
        return type.cast(DynamicFieldAccessorRegistry.convert(get(target, name), type));
    }

    /**
     * 通过 getter 方法引用读取字段，属性名和类型从方法引用解析。
     * <p>
     * 示例：{@code DynamicFields.get(command, AuditLog::getResult)}。
     *
     * @param target 目标对象
     * @param getter getter 方法引用
     * @param <T>    对象类型
     * @param <R>    返回值类型
     * @return 转换后的字段值
     */
    public static <T, R> R get(T target, SFunction<T, R> getter) {
        TypedField<R> field = DynamicFieldAccessorRegistry.resolveGetter(getter);
        Object value = get(target, field.name());
        return field.type().cast(DynamicFieldAccessorRegistry.convert(value, field.type()));
    }

    /**
     * 通过 getter 方法引用写入字段，属性名和类型从方法引用解析
     *
     * @param target 目标对象
     * @param getter getter 方法引用
     * @param value  字段值
     * @param <T>    对象类型
     * @param <R>    字段类型
     */
    public static <T, R> void set(T target, SFunction<T, R> getter, R value) {
        TypedField<R> field = DynamicFieldAccessorRegistry.resolveGetter(getter);
        set(target, field.name(), value);
    }

    /**
     * 写入字段值并按字段声明类型转换
     *
     * @param target 目标对象
     * @param name   属性名
     * @param value  字段值
     */
    public static void set(Object target, String name, Object value) {
        DynamicFieldAccessorRegistry.write(target, name, value, false);
    }

    /**
     * 字段存在时写入，不存在时忽略，主要用于数据库行和 JSON 未知属性
     *
     * @param target 目标对象
     * @param name   属性名
     * @param value  字段值
     */
    public static void setIfPresent(Object target, String name, Object value) {
        DynamicFieldAccessorRegistry.write(target, name, value, true);
    }

    /**
     * 将 Map 中的已知字段写入目标对象，未知键自动忽略
     *
     * @param targetType 目标类型
     * @param values     字段值
     * @param <T>        目标类型
     * @return 填充后的对象
     */
    public static <T> T fromMap(Class<T> targetType, Map<String, ?> values) {
        Objects.requireNonNull(targetType, "目标类型不能为空");
        T target;
        try {
            target = targetType.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("动态字段对象缺少无参构造函数：" + targetType.getName(), e);
        }
        if (Objects.nonNull(values)) {
            values.forEach((name, value) -> setIfPresent(target, name, value));
        }
        return target;
    }

    /**
     * 复制源对象与目标对象共同支持的动态字段和普通字段
     *
     * @param source 源对象
     * @param target 目标对象
     */
    public static void copy(Object source, Object target) {
        Map<String, FieldAccessor> sourceFields = DynamicFieldAccessorRegistry.accessors(source.getClass());
        for (FieldAccessor sourceAccessor : sourceFields.values()) {
            FieldAccessor targetAccessor =
                    DynamicFieldAccessorRegistry.findAccessor(target.getClass(), sourceAccessor.name());
            if (Objects.isNull(targetAccessor)
                    || (!sourceAccessor.dynamic() && !targetAccessor.dynamic())) {
                continue;
            }
            DynamicFieldAccessorRegistry.write(target, targetAccessor,
                    DynamicFieldAccessorRegistry.read(source, sourceAccessor));
        }
    }

    /**
     * 导出对象全部可读属性，包含普通字段和动态字段
     *
     * @param target 目标对象
     * @return 有序属性 Map
     */
    public static Map<String, Object> toMap(Object target) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (FieldAccessor accessor : DynamicFieldAccessorRegistry.accessors(target.getClass()).values()) {
            values.put(accessor.name(), DynamicFieldAccessorRegistry.read(target, accessor));
        }
        return values;
    }

    /**
     * 导出当前对象由字段组声明的动态值
     *
     * @param target 目标对象
     * @return 有序动态字段 Map
     */
    public static Map<String, Object> dynamicValues(Object target) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (FieldAccessor accessor : DynamicFieldAccessorRegistry.accessors(target.getClass()).values()) {
            if (accessor.dynamic()) {
                values.put(accessor.name(), DynamicFieldAccessorRegistry.read(target, accessor));
            }
        }
        return values;
    }

    /**
     * 将下划线属性名转换为驼峰形式
     *
     * @param name 属性名
     * @return 规范化属性名
     */
    public static String normalizeName(String name) {
        if (Objects.isNull(name) || name.indexOf('_') < 0) {
            return name;
        }
        StringBuilder result = new StringBuilder(name.length());
        boolean upperNext = false;
        for (int i = 0; i < name.length(); i++) {
            char current = name.charAt(i);
            if (current == '_') {
                upperNext = true;
            } else if (upperNext) {
                result.append(Character.toUpperCase(current));
                upperNext = false;
            } else {
                result.append(current);
            }
        }
        return result.toString();
    }

    /**
     * 将驼峰属性名转换为下划线列名
     *
     * @param name 属性名
     * @return 下划线名称
     */
    public static String toColumnName(String name) {
        StringBuilder result = new StringBuilder(name.length() + 4);
        for (int i = 0; i < name.length(); i++) {
            char current = name.charAt(i);
            if (Character.isUpperCase(current)) {
                if (i > 0) {
                    result.append('_');
                }
                result.append(Character.toLowerCase(current));
            } else {
                result.append(current);
            }
        }
        return result.toString();
    }
}