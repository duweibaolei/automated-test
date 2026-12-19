package com.dwl.web.config;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.ValueSerializerModifier;
import tools.jackson.databind.ser.std.StdSerializer;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.common.DaoConstant.FIELD_ID;

/**
 * 业务主键字符串化序列化修正器
 * <p>
 * 雪花 ID 为 19 位整数，超出 JS 安全整数范围，前端在 JSON 解析阶段就会丢精度。
 * 本修正器只把名称为 {@code id} / {@code xxxId} 的 Long 属性以及 {@code xxxIds} 的
 * Long 集合输出为字符串，计数、耗时、分页等其它数值字段保持数字类型
 *
 * @Author ByDWL
 */
public class BusinessIdToStringSerializerModifier extends ValueSerializerModifier {

    /**
     * 外键属性名后缀
     *
     */
    private static final String ID_SUFFIX = "Id";

    /**
     * 外键集合属性名后缀
     *
     */
    private static final String IDS_SUFFIX = "Ids";

    /**
     * 按属性名与类型替换序列化器
     *
     * @param config         序列化配置
     * @param beanDesc       Bean 描述
     * @param beanProperties 属性写入器列表
     * @return 属性写入器列表
     */
    @Override
    public List<BeanPropertyWriter> changeProperties(SerializationConfig config,
                                                     BeanDescription.Supplier beanDesc,
                                                     List<BeanPropertyWriter> beanProperties) {
        for (BeanPropertyWriter writer : beanProperties) {
            if (isLongProperty(writer)) {
                writer.assignSerializer(ToStringSerializer.instance);
                continue;
            }
            if (isIdCollectionProperty(writer)) {
                writer.assignSerializer(LongIdCollectionToStringSerializer.INSTANCE);
            }
        }
        return beanProperties;
    }

    /**
     * 判断是否为 Long 类型业务主键属性
     *
     * @param writer 属性写入器
     * @return 是则返回 true
     */
    private boolean isLongProperty(BeanPropertyWriter writer) {
        Class<?> rawType = rawType(writer);
        if (rawType != Long.class && rawType != long.class) {
            return false;
        }
        String name = writer.getName();
        return FIELD_ID.equals(name) || name.endsWith(ID_SUFFIX);
    }

    /**
     * 判断是否为 Long 元素的外键集合属性
     *
     * @param writer 属性写入器
     * @return 是则返回 true
     */
    private boolean isIdCollectionProperty(BeanPropertyWriter writer) {
        Class<?> rawType = rawType(writer);
        if (Objects.isNull(rawType) || !Collection.class.isAssignableFrom(rawType)
                || !writer.getName().endsWith(IDS_SUFFIX)) {
            return false;
        }
        JavaType contentType = writer.getType().getContentType();
        Class<?> elementType = Objects.isNull(contentType) ? null : contentType.getRawClass();
        return elementType == Long.class || elementType == long.class;
    }

    /**
     * 取属性原始类型
     *
     * @param writer 属性写入器
     * @return 原始类型，不可判定时返回 null
     */
    private Class<?> rawType(BeanPropertyWriter writer) {
        return Objects.isNull(writer.getType()) ? null : writer.getType().getRawClass();
    }

    /**
     * Long 外键集合字符串序列化器
     * <p>
     * 逐元素输出字符串，避免集合内雪花 ID 丢精度
     */
    static final class LongIdCollectionToStringSerializer extends StdSerializer<Object> implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 单例
         */
        private static final LongIdCollectionToStringSerializer INSTANCE =
                new LongIdCollectionToStringSerializer();

        private LongIdCollectionToStringSerializer() {
            super(Object.class);
        }

        /**
         * 将集合内元素逐个输出为 JSON 字符串
         *
         * @param value     待序列化集合
         * @param generator JSON 输出器
         * @param provider  序列化上下文
         */
        @Override
        public void serialize(Object value, JsonGenerator generator,
                              SerializationContext provider) {
            generator.writeStartArray();
            for (Object element : (Collection<?>) value) {
                if (Objects.isNull(element)) {
                    generator.writeNull();
                } else {
                    generator.writeString(element.toString());
                }
            }
            generator.writeEndArray();
        }
    }
}
