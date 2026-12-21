package com.dwl.mq.config;

import com.dwl.common.ddd.DomainEvent;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.execution.ExecutionTaskStatus;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import com.dwl.model.domain.code_analysis.event.ChangeAnalysisCompletedEvent;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.event.TaskCompletedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;

import java.time.LocalDateTime;
import java.util.List;

import static com.dwl.common.constant.mq.MqConstant.JSON_TRUSTED_PACKAGES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatObject;

/**
 * JSON 消息转换器收发一致性测试
 * <p>
 * 生产端用该转换器序列化事件并写入类型头，消费端按同一个头还原事件类型；
 * 类型还原要求事件类所在包在受信包内，否则消费端直接抛异常、消息反复重投无法消费。
 * 本测试不依赖 RabbitMQ Broker，只验证生产端与消费端共用的转换器契约。
 *
 * @Author ByDWL
 */
class JacksonMessageConverterTest {

    /**
     * 与被测配置保持同一实例来源
     */
    private final MessageConverter converter = new RabbitMqConfig().jacksonMessageConverter();

    /**
     * 领域事件应能由同一转换器完成序列化与反序列化
     */
    @Test
    void shouldRoundTripDomainEventThroughSameConverter() {
        ChangeAnalysisCompletedEvent event = new ChangeAnalysisCompletedEvent(ChangeAnalysis.create(
                "AN-20261217-0001", 1L, "master", "a1b2c3", "d4e5f6",
                SourceType.MANUAL.getCode(), 7L));

        Message message = converter.toMessage(event, new MessageProperties());
        assertThatObject(message.getMessageProperties().getHeader("__TypeId__"))
                .as("类型头缺失时消费端无法还原事件类型")
                .isEqualTo(ChangeAnalysisCompletedEvent.class.getName());

        Object consumed = converter.fromMessage(message);

        assertThatObject(consumed).isInstanceOf(ChangeAnalysisCompletedEvent.class);
        ChangeAnalysisCompletedEvent actual = (ChangeAnalysisCompletedEvent) consumed;
        assertThat(actual.getAnalysisId()).isEqualTo(event.getAnalysisId());
        assertThat(actual.getAnalysisNo()).isEqualTo("AN-20261217-0001");
        assertThat(actual.getRepoId()).isEqualTo(1L);
        assertThat(actual.getTriggerSource()).isEqualTo(SourceType.MANUAL.getCode());
        assertThat(actual.getCompletedAt()).isEqualTo(event.getCompletedAt());
        assertThat(actual.getEventId()).isEqualTo(event.getEventId());
    }

    /**
     * 任务完成事件应保持扁平 JSON 字段契约并可往返反序列化
     */
    @Test
    void shouldRoundTripTaskCompletedEventThroughSameConverter() {
        LocalDateTime startTime = LocalDateTime.of(2026, 12, 18, 10, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 12, 18, 10, 1);
        TestTask task = TestTask.builder()
                .id(1L).taskNo("TK-0001").taskName("冒烟任务")
                .status(ExecutionTaskStatus.COMPLETED.getCode())
                .totalCount(2).passCount(1).failCount(1).skipCount(0)
                .startTime(startTime).endTime(endTime).durationMs(60000L).attemptNo(2)
                .build();
        TaskCompletedEvent event = new TaskCompletedEvent(task);

        Message message = converter.toMessage(event, new MessageProperties());
        Object consumed = converter.fromMessage(message);

        assertThatObject(consumed).isInstanceOf(TaskCompletedEvent.class);
        TaskCompletedEvent actual = (TaskCompletedEvent) consumed;
        assertThat(actual.getTaskId()).isEqualTo(1L);
        assertThat(actual.getTaskNo()).isEqualTo("TK-0001");
        assertThat(actual.getStatus()).isEqualTo(ExecutionTaskStatus.COMPLETED.getCode());
        assertThat(actual.getTotalCount()).isEqualTo(2);
        assertThat(actual.getPassCount()).isEqualTo(1);
        assertThat(actual.getFailCount()).isEqualTo(1);
        assertThat(actual.getStartTime()).isEqualTo(startTime);
        assertThat(actual.getEndTime()).isEqualTo(endTime);
        assertThat(actual.getDurationMs()).isEqualTo(60000L);
        assertThat(actual.getAttemptNo()).isEqualTo(2);
        assertThat(actual.getCompletedAt()).isEqualTo(event.getCompletedAt());
        assertThat(actual.getEventId()).isEqualTo(event.getEventId());
    }

    /**
     * 受信包应覆盖全部领域事件所在包
     * <p>
     * 受信包是精确包名匹配，新增业务域事件包时容易漏配，这里用扫描兜住
     */
    @Test
    void shouldTrustEveryDomainEventPackage() {
        List<String> eventPackages = scanDomainEventPackages();

        assertThat(eventPackages).as("未扫描到任何领域事件类，检查测试类路径").isNotEmpty();
        assertThat(JSON_TRUSTED_PACKAGES)
                .as("以下领域事件所在包不在受信包内，消费端会拒绝反序列化")
                .containsAll(eventPackages);
    }

    /**
     * 扫描全部领域事件类所在包
     *
     * @return 事件包名列表
     */
    private List<String> scanDomainEventPackages() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(DomainEvent.class));
        return scanner.findCandidateComponents("com.dwl").stream()
                .map(BeanDefinition::getBeanClassName)
                .map(this::packageOf)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * 取类所在包
     *
     * @param className 类全限定名
     * @return 包名
     */
    private String packageOf(String className) {
        try {
            return Class.forName(className).getPackageName();
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("领域事件类不可加载：" + className, e);
        }
    }
}
