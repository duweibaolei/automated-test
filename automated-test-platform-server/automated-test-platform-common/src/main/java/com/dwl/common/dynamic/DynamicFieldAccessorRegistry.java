package com.dwl.common.dynamic;

import com.baomidou.mybatisplus.core.toolkit.LambdaUtils;
import com.baomidou.mybatisplus.core.toolkit.support.LambdaMeta;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;

import java.beans.Introspector;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 动态字段访问器注册与反射读写支撑
 * <p>
 * 缓存类字段访问器与 getter 元数据，提供按名称读写、类型转换和字段扫描能力，
 * 供 {@link DynamicFields} 公共入口调用
 *
 * @Author ByDWL
 */
final class DynamicFieldAccessorRegistry {

    /** 类及其字段访问器缓存 */
    private static final Map<Class<?>, Map<String, FieldAccessor>> CLASS_CACHE = new ConcurrentHashMap<>();
    /** 方法引用与字段元数据缓存 */
    private static final Map<SFunction<?, ?>, TypedField<?>> LAMBDA_CACHE = new ConcurrentHashMap<>();

    private DynamicFieldAccessorRegistry() {
    }

    /** 解析 getter 方法引用对应的字段名和返回类型 */
    @SuppressWarnings("unchecked")
    static <R> TypedField<R> resolveGetter(SFunction<?, R> getter) {
        return (TypedField<R>) LAMBDA_CACHE.computeIfAbsent(getter, key -> {
            LambdaMeta meta = LambdaUtils.extract(key);
            String methodName = meta.getImplMethodName();
            String propertyName = toPropertyName(methodName);
            try {
                Class<?> declaringType = meta.getInstantiatedClass();
                Class<?> returnType = declaringType.getMethod(methodName).getReturnType();
                return new TypedField<>(propertyName, returnType);
            } catch (NoSuchMethodException e) {
                throw new IllegalArgumentException("无法解析 getter 方法：" + methodName, e);
            }
        });
    }

    /** 将 getXxx/isXxx 方法名转换为属性名 */
    private static String toPropertyName(String methodName) {
        if (methodName.startsWith("get") && methodName.length() > 3) {
            return Introspector.decapitalize(methodName.substring(3));
        }
        if (methodName.startsWith("is") && methodName.length() > 2) {
            return Introspector.decapitalize(methodName.substring(2));
        }
        throw new IllegalArgumentException("仅支持 getter 方法引用：" + methodName);
    }

    /** 按名称写入字段，支持忽略未知字段 */
    static void write(Object target, String name, Object value, boolean ignoreUnknown) {
        FieldAccessor accessor = findAccessor(target.getClass(), name);
        if (Objects.isNull(accessor)) {
            if (ignoreUnknown) {
                return;
            }
            throw new IllegalArgumentException("未知动态字段：" + name);
        }
        write(target, accessor, value);
    }

    /** 按访问器写入字段并转换类型 */
    static void write(Object target, FieldAccessor accessor, Object value) {
        Object converted = convert(value, accessor.type());
        if (accessor.dynamic()) {
            if (target instanceof DynamicFieldSupport support) {
                support.valueStore().put(accessor.name(), converted);
                return;
            }
            throw new IllegalStateException("动态字段目标必须继承 DynamicFieldSupport：" + target.getClass().getName());
        }
        Field field = accessor.field();
        if (Modifier.isFinal(field.getModifiers())) {
            throw new IllegalStateException("最终字段不允许通过动态方式写入：" + accessor.name());
        }
        try {
            field.trySetAccessible();
            field.set(target, converted);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("字段写入失败：" + accessor.name(), e);
        }
    }

    /** 按访问器读取字段 */
    static Object read(Object target, FieldAccessor accessor) {
        if (accessor.dynamic()) {
            if (target instanceof DynamicFieldSupport support) {
                return support.valueStore().get(accessor.name());
            }
            return null;
        }
        try {
            Field field = accessor.field();
            field.trySetAccessible();
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("字段读取失败：" + accessor.name(), e);
        }
    }

    /** 读取必须存在的字段访问器 */
    static FieldAccessor requireAccessor(Class<?> targetType, String name) {
        FieldAccessor accessor = findAccessor(targetType, name);
        if (Objects.isNull(accessor)) {
            throw new IllegalArgumentException("未知动态字段：" + name);
        }
        return accessor;
    }

    /** 查找字段访问器，不存在时返回 null */
    static FieldAccessor findAccessor(Class<?> targetType, String name) {
        if (Objects.isNull(name)) {
            return null;
        }
        return accessors(targetType).get(DynamicFields.normalizeName(name));
    }

    /** 获取类字段访问器映射 */
    static Map<String, FieldAccessor> accessors(Class<?> targetType) {
        return CLASS_CACHE.computeIfAbsent(targetType, DynamicFieldAccessorRegistry::scan);
    }

    /** 扫描类及注解来源字段，生成访问器映射 */
    private static Map<String, FieldAccessor> scan(Class<?> targetType) {
        Map<String, FieldAccessor> result = new LinkedHashMap<>();
        Class<?> current = targetType;
        while (Objects.nonNull(current) && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())
                        || Modifier.isTransient(field.getModifiers())
                        || field.getDeclaringClass() == DynamicFieldSupport.class) {
                    continue;
                }
                result.putIfAbsent(field.getName(), new FieldAccessor(field.getName(), field.getType(), field, false));
            }
            current = current.getSuperclass();
        }
        DynamicFieldSource source = targetType.getAnnotation(DynamicFieldSource.class);
        if (Objects.nonNull(source)) {
            Set<String> excluded = Arrays.stream(source.exclude())
                    .map(DynamicFields::normalizeName)
                    .collect(Collectors.toSet());
            for (Field field : collectSourceFields(source.value(), source.includeSuperclass())) {
                if (Modifier.isStatic(field.getModifiers())
                        || Modifier.isTransient(field.getModifiers())
                        || field.getDeclaringClass() == DynamicFieldSupport.class
                        || excluded.contains(field.getName())) {
                    continue;
                }
                result.putIfAbsent(field.getName(),
                        new FieldAccessor(field.getName(), field.getType(), null, true));
            }
        }
        return Map.copyOf(result);
    }

    /** 收集来源类自身及可选父类的实例字段 */
    private static List<Field> collectSourceFields(Class<?> sourceType, boolean includeSuperclass) {
        List<Field> fields = new ArrayList<>();
        Class<?> current = sourceType;
        while (Objects.nonNull(current) && current != Object.class) {
            fields.addAll(List.of(current.getDeclaredFields()));
            if (!includeSuperclass) {
                break;
            }
            current = current.getSuperclass();
        }
        return fields;
    }

    /** 将值转换为目标声明类型 */
    static Object convert(Object value, Class<?> targetType) {
        if (Objects.isNull(value) || Objects.isNull(targetType) || targetType == Object.class) {
            return value;
        }
        Class<?> boxedType = box(targetType);
        if (boxedType.isInstance(value)) {
            return value;
        }
        if (boxedType == String.class) {
            return value.toString();
        }
        if (boxedType == Integer.class) {
            return new BigDecimal(value.toString().trim()).intValue();
        }
        if (boxedType == Long.class) {
            return new BigDecimal(value.toString().trim()).longValue();
        }
        if (boxedType == Short.class) {
            return new BigDecimal(value.toString().trim()).shortValue();
        }
        if (boxedType == Byte.class) {
            return new BigDecimal(value.toString().trim()).byteValue();
        }
        if (boxedType == Double.class) {
            return Double.valueOf(value.toString().trim());
        }
        if (boxedType == Float.class) {
            return Float.valueOf(value.toString().trim());
        }
        if (boxedType == Boolean.class) {
            return Boolean.valueOf(value.toString().trim());
        }
        if (boxedType == Character.class) {
            String text = value.toString();
            return text.isEmpty() ? null : text.charAt(0);
        }
        if (boxedType.isEnum()) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            Enum<?> enumValue = Enum.valueOf((Class<? extends Enum>) boxedType, value.toString());
            return enumValue;
        }
        return value;
    }

    /** 基本类型转包装类型 */
    private static Class<?> box(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        return type;
    }

    /** 字段访问器元数据 */
    record FieldAccessor(String name, Class<?> type, Field field, boolean dynamic) {
    }

    /** 类型化字段定义 */
    record TypedField<R>(String name, Class<R> type) {
    }
}