package com.dwl.service.test_management.infrastructure.alert;

import com.dwl.service.test_management.application.port.CaseGenerationAlertPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 自动生成用例异常告警日志适配器
 * <p>
 * 当前以 ERROR 级别结构化日志作为告警通道，后续接入外部告警平台时替换本适配器即可
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class LogCaseGenerationAlertAdapter implements CaseGenerationAlertPort {

    /**
     * 上报自动生成用例异常告警
     *
     * @param analysisId 分析 ID
     * @param reason     告警原因
     */
    @Override
    public void alert(Long analysisId, String reason) {
        log.error("自动生成用例异常告警：analysisId={}，reason={}", analysisId, reason);
    }
}
