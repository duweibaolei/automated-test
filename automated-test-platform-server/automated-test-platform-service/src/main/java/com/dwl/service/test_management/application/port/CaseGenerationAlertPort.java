package com.dwl.service.test_management.application.port;

/**
 * 自动生成用例异常告警端口
 * <p>
 * 由应用层声明，生成失败、部分失败或异常中断时上报告警，屏蔽具体告警通道
 *
 * @Author ByDWL
 */
public interface CaseGenerationAlertPort {

    /**
     * 上报自动生成用例异常告警
     *
     * @param analysisId 分析 ID
     * @param reason     告警原因
     */
    void alert(Long analysisId, String reason);
}
