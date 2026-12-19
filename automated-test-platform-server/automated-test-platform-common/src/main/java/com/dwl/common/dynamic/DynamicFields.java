package com.dwl.common.dynamic;


import com.baomidou.mybatisplus.core.toolkit.LambdaUtils;
import com.baomidou.mybatisplus.core.toolkit.support.LambdaMeta;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;

import java.beans.Introspector;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 动态字段反射工具。
 * <p>
 * 统一缓存普通字段与注解字段组元数据，并提供按名称读写、类型转换、Map 转换和对象复制能力。
 *
 * @Author ByDWL
 */
public final class DynamicFields {

    private static final Map<Class<?>, Map<String, FieldAccessor>> CLASS_CACHE = new ConcurrentHashMap<>();

    private static final Map<SFunction<?, ?>, TypedField<?>> LAMBDA_CACHE = new ConcurrentHashMap<>();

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
        FieldAccessor accessor = requireAccessor(target.getClass(), name);
        return read(target, accessor);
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
        return type.cast(convert(get(target, name), type));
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
        TypedField<R> field = resolveGetter(getter);
        return field.type().cast(convert(get(target, field.name()), field.type()));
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
        TypedField<R> field = resolveGetter(getter);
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
        write(target, name, value, false);
    }

    /**
     * 字段存在时写入，不存在时忽略，主要用于数据库行和 JSON 未知属性
     *
     * @param target 目标对象
     * @param name   属性名
     * @param value  字段值
     */
    public static void setIfPresent(Object target, String name, Object value) {
        write(target, name, value, true);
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
        Map<String, FieldAccessor> sourceFields = accessors(source.getClass());
        for (FieldAccessor sourceAccessor : sourceFields.values()) {
            FieldAccessor targetAccessor = findAccessor(target.getClass(), sourceAccessor.name());
            if (Objects.isNull(targetAccessor)
                    || (!sourceAccessor.dynamic() && !targetAccessor.dynamic())) {
                continue;
            }
            write(target, targetAccessor, read(source, sourceAccessor));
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
        for (FieldAccessor accessor : accessors(target.getClass()).values()) {
            values.put(accessor.name(), read(target, accessor));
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
        for (FieldAccessor accessor : accessors(target.getClass()).values()) {
            if (accessor.dynamic()) {
                values.put(accessor.name(), read(target, accessor));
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

    /**
     * 解析 getter 方法引用对应的字段名和返回类型
     *
     * @param getter getter 方法引用
     * @param <R>    返回值类型
     * @return 类型化字段定义
     */
    @SuppressWarnings("unchecked")
    private static <R> TypedField<R> resolveGetter(SFunction<?, R> getter) {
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

    /**
     * 将 getXxx/isXxx 方法名转换为属性名
     *
     * @param methodName 方法名
     * @return 属性名
     */
    private static String toPropertyName(String methodName) {
        if (methodName.startsWith("get") && methodName.length() > 3) {
            return Introspector.decapitalize(methodName.substring(3));
        }
        if (methodName.startsWith("is") && methodName.length() > 2) {
            return Introspector.decapitalize(methodName.substring(2));
        }
        throw new IllegalArgumentException("仅支持 getter 方法引用：" + methodName);
    }

    private static void write(Object target, String name, Object value, boolean ignoreUnknown) {
        FieldAccessor accessor = findAccessor(target.getClass(), name);
        if (Objects.isNull(accessor)) {
            if (ignoreUnknown) {
                return;
            }
            throw new IllegalArgumentException("未知动态字段：" + name);
        }
        write(target, accessor, value);
    }

    private static void write(Object target, FieldAccessor accessor, Object value) {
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

    private static Object read(Object target, FieldAccessor accessor) {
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

    private static FieldAccessor requireAccessor(Class<?> targetType, String name) {
        FieldAccessor accessor = findAccessor(targetType, name);
        if (Objects.isNull(accessor)) {
            throw new IllegalArgumentException("未知动态字段：" + name);
        }
        return accessor;
    }

    private static FieldAccessor findAccessor(Class<?> targetType, String name) {
        if (Objects.isNull(name)) {
            return null;
        }
        return accessors(targetType).get(normalizeName(name));
    }

    private static Map<String, FieldAccessor> accessors(Class<?> targetType) {
        return CLASS_CACHE.computeIfAbsent(targetType, DynamicFields::scan);
    }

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

    /**
     * 收集来源类自身及可选父类的实例字段
     *
     * @param sourceType        来源类型
     * @param includeSuperclass 是否包含父类字段
     * @return 字段集合，子类字段优先
     */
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

    private static Object convert(Object value, Class<?> targetType) {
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

    private record FieldAccessor(String name, Class<?> type, Field field, boolean dynamic) {
    }

    private record TypedField<R>(String name, Class<R> type) {
    }
}
