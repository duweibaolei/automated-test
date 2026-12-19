package com.dwl.common.util;


import com.dwl.common.ddd.Entity;
import com.dwl.common.dynamic.DynamicFields;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.beans.BeanUtils;

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * Bean 对象复制工具
 * <p>
 * 基于 Spring BeanUtils 按同名属性复制，支持新对象、已有对象、列表及额外字段映射，
 * 主要用于领域对象到视图对象的转换。
 *
 * @Author ByDWL
 */
@Schema(description = """
        Bean 对象复制工具
        
        基于 Spring BeanUtils 按同名属性复制，支持新对象、已有对象、列表及额外字段映射，
        主要用于领域对象到视图对象的转换。
        """)
public final class BeanCopyUtils {

    /**
     * 私有构造函数，防止实例化
     */
    private BeanCopyUtils() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 复制同名属性到目标类型，目标类型需提供无参构造函数
     *
     * @param source     源对象，为空时返回 null
     * @param targetType 目标类型
     * @param <S>        源类型
     * @param <T>        目标类型
     * @return 目标对象
     * @throws IllegalStateException 目标类型缺少可用的无参构造函数或反射创建失败时抛出
     */
    public static <S, T> T copy(S source, Class<T> targetType) {
        return copy(source, targetType, null);
    }

    /**
     * 复制同名属性，并补偿非同名字段或额外派生字段
     *
     * @param source     源对象，为空时返回 null
     * @param targetType 目标类型
     * @param extra      额外映射逻辑，可为空
     * @param <S>        源类型
     * @param <T>        目标类型
     * @return 目标对象
     * @throws IllegalStateException 目标类型缺少可用的无参构造函数或反射创建失败时抛出
     */
    public static <S, T> T copy(S source, Class<T> targetType, BiConsumer<S, T> extra) {
        if (Objects.isNull(source)) {
            return null;
        }
        try {
            // 通过无参构造创建目标对象，再由 Spring BeanUtils 按属性描述符复制（含父类字段）
            T target = targetType.getDeclaredConstructor().newInstance();
            return copyInto(source, target, extra);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("对象复制失败，目标类型缺少可用的无参构造函数：" + targetType.getName(), e);
        }
    }

    /**
     * 复制同名属性到已有目标对象，保留目标对象身份与未匹配字段
     *
     * @param source 源对象，为空时返回 null
     * @param target 目标对象
     * @param <S>    源类型
     * @param <T>    目标类型
     */
    public static <S, T> void copyInto(S source, T target) {
        copyInto(source, target, null);
    }

    /**
     * 复制同名属性到已有目标对象，并执行额外映射
     *
     * @param source 源对象，为空时返回 null
     * @param target 目标对象
     * @param extra  额外映射逻辑，可为空
     * @param <S>    源类型
     * @param <T>    目标类型
     * @return 填充后的目标对象
     */
    public static <S, T> T copyInto(S source, T target, BiConsumer<S, T> extra) {
        if (Objects.isNull(source)) {
            return null;
        }
        Objects.requireNonNull(target, "目标对象不能为空");
        BeanUtils.copyProperties(source, target);
        copyEntityId(source, target);
        DynamicFields.copy(source, target);
        if (Objects.nonNull(extra)) {
            extra.accept(source, target);
        }
        return target;
    }

    /**
     * 补偿复制实体主键，避免泛型 ID 在 JavaBean 内省中被识别为 Serializable 后跳过复制
     *
     * @param source 源对象
     * @param target 目标对象
     */
    private static void copyEntityId(Object source, Object target) {
        if (source instanceof Entity<?> entity) {
            DynamicFields.setIfPresent(target, "id", entity.getId());
        }
    }

    /**
     * 批量复制同名属性到目标类型
     *
     * @param sources    源对象列表，为空时返回空列表
     * @param targetType 目标类型
     * @param <S>        源类型
     * @param <T>        目标类型
     * @return 目标对象列表
     * @throws IllegalStateException 目标类型缺少可用的无参构造函数或反射创建失败时抛出
     */
    public static <S, T> List<T> copyList(List<S> sources, Class<T> targetType) {
        return copyList(sources, targetType, null);
    }

    /**
     * 批量复制同名属性，并对每个元素执行额外映射
     *
     * @param sources    源对象列表，为空时返回空列表
     * @param targetType 目标类型
     * @param extra      每个元素的额外映射逻辑，可为空
     * @param <S>        源类型
     * @param <T>        目标类型
     * @return 目标对象列表
     * @throws IllegalStateException 目标类型缺少可用的无参构造函数或反射创建失败时抛出
     */
    public static <S, T> List<T> copyList(List<S> sources, Class<T> targetType,
                                          BiConsumer<S, T> extra) {
        if (Objects.isNull(sources) || sources.isEmpty()) {
            return List.of();
        }
        return sources.stream()
                .map(source -> copy(source, targetType, extra))
                .toList();
    }
}
