package com.dwl.mq.domain.consumer.handler;

import com.dwl.model.domain.code_analysis.event.AffectedScopeSelectionChangedEvent;
import com.dwl.model.domain.code_analysis.port.AffectedCaseSelectionPort;
import com.dwl.mq.domain.consumer.DomainEventDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 影响范围圈选变更同步处理器
 * <p>
 * 消费人工圈选变更事件，按当前选中的影响范围重算用例关联：不再命中的关联物理删除，
 * 新命中的用例补写。与完成事件不同，本处理器不创建自动任务，避免每次勾选都生成任务。
 * 处理异常向上抛出，由分发器 basicNack 处理，已落库的圈选结果不受影响。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AffectedScopeSelectionChangedHandler
        implements DomainEventDispatcher.DomainEventHandler<AffectedScopeSelectionChangedEvent> {

    /** 协作依赖：{@link AffectedCaseSelectionPort} */
    private final AffectedCaseSelectionPort affectedCaseSelectionPort;

    /**
     * 处理圈选变更事件
     *
     * @param event 圈选变更事件
     */
    @Override
    public void handle(AffectedScopeSelectionChangedEvent event) {
        if (Objects.isNull(event) || Objects.isNull(event.getAnalysisId())) {
            log.warn("影响范围圈选变更事件缺少 analysisId，已跳过");
            return;
        }
        int inserted = affectedCaseSelectionPort.recomputeAffectedCases(event.getAnalysisId());
        log.info("受影响用例重算完成：analysisId={}，inserted={}",
                event.getAnalysisId(), inserted);
    }

    /**
     * 声明处理的事件类型
     *
     * @return 圈选变更事件类型
     */
    @Override
    public Class<AffectedScopeSelectionChangedEvent> eventType() {
        return AffectedScopeSelectionChangedEvent.class;
    }
}
