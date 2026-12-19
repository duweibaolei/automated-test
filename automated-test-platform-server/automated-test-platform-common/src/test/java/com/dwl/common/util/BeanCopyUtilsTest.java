package com.dwl.common.util;

import com.dwl.common.ddd.Entity;
import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.junit.jupiter.api.Test;

import java.io.Serial;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Bean 对象复制工具测试
 *
 * @Author ByDWL
 */
@Schema(description = "Bean 对象复制工具测试")
class BeanCopyUtilsTest {

    /**
     * 验证泛型实体的主键与审计字段可以复制到 Long 类型的视图对象
     */
    @Test
    void shouldCopyIdAndAuditFieldsFromGenericEntity() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 16, 23, 0);
        LocalDateTime updatedAt = createdAt.plusMinutes(10);
        LongEntity source = new LongEntity();
        source.setId(1001L);
        source.setCreatedAt(createdAt);
        source.setUpdatedAt(updatedAt);

        LongIdVO target = BeanCopyUtils.copy(source, LongIdVO.class);

        assertThat(target.getId()).isEqualTo(1001L);
        assertThat(target.getCreatedAt()).isEqualTo(createdAt);
        assertThat(target.getUpdatedAt()).isEqualTo(updatedAt);
    }

    /**
     * 验证 record 的同名组件可以复制到普通 JavaBean
     */
    @Test
    void shouldCopyRecordComponentsToJavaBean() {
        StepRecord source = new StepRecord(2, "click", "#submit");

        StepBean target = BeanCopyUtils.copy(source, StepBean.class);

        assertThat(target.getStepOrder()).isEqualTo(2);
        assertThat(target.getActionType()).isEqualTo("click");
        assertThat(target.getLocatorValue()).isEqualTo("#submit");
    }

    /**
     * 验证复制到已有对象时保留目标身份、未匹配字段并执行差异回调
     */
    @Test
    void shouldCopyIntoExistingTargetAndKeepUnmatchedFields() {
        StepRecord source = new StepRecord(3, "input", "#username");
        StepBean target = new StepBean();
        target.setStepOrder(1);
        target.setActionType("click");

        StepBean result = BeanCopyUtils.copyInto(source, target, (record, bean) ->
                bean.setLocatorValue("legacy-" + record.locatorValue()));

        assertThat(result).isSameAs(target);
        assertThat(target.getStepOrder()).isEqualTo(3);
        assertThat(target.getActionType()).isEqualTo("input");
        assertThat(target.getLocatorValue()).isEqualTo("legacy-#username");
    }

    /**
     * 仅用于验证 record 复制的源对象
     */
    public record StepRecord(Integer stepOrder, String actionType, String locatorValue) {
    }

    /**
     * 仅用于验证 record 复制的目标对象
     */
    @Data
    public static class StepBean {
        private Integer stepOrder;
        private String actionType;
        private String locatorValue;
    }

    /**
     * 仅用于验证泛型主键的实体
     */
    public static final class LongEntity extends Entity<Long> {
        @Serial
        private static final long serialVersionUID = 1L;
    }

    /**
     * 仅用于验证主键复制的视图对象
     */
    @DynamicFieldSource(value = LongEntity.class, includeSuperclass = false)
    public static final class LongIdVO extends BaseVO {
        @Serial
        private static final long serialVersionUID = 1L;
    }
}
