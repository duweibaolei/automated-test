package com.dwl.service.quality.application.service.defect;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.quality.application.command.DefectIdCommand;
import com.dwl.service.quality.application.handler.defect.command.lifecycle.CloseDefectCommandHandler;
import com.dwl.service.quality.application.handler.defect.command.lifecycle.ReopenDefectCommandHandler;
import com.dwl.service.quality.application.handler.defect.command.lifecycle.ResolveDefectCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 缺陷状态流转应用服务
 * <p>
 * 编排缺陷解决、关闭和重新打开，写操作走 CommandHandler。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        缺陷状态流转应用服务
        
        编排缺陷解决、关闭和重新打开，写操作走 CommandHandler。
        """)
public class DefectLifecycleService implements ApplicationService {

    /** 协作依赖：{@link ResolveDefectCommandHandler} */
    private final ResolveDefectCommandHandler resolveDefectCommandHandler;
    /** 协作依赖：{@link CloseDefectCommandHandler} */
    private final CloseDefectCommandHandler closeDefectCommandHandler;
    /** 协作依赖：{@link ReopenDefectCommandHandler} */
    private final ReopenDefectCommandHandler reopenDefectCommandHandler;

    /**
     * 解决缺陷
     *
     * @param command 缺陷 ID 命令
     */
    public void resolveDefect(DefectIdCommand command) {
        log.info("解决缺陷：defectId={}", command.getDefectId());
        resolveDefectCommandHandler.handle(command);
    }

    /**
     * 关闭缺陷
     *
     * @param command 缺陷 ID 命令
     */
    public void closeDefect(DefectIdCommand command) {
        log.info("关闭缺陷：defectId={}", command.getDefectId());
        closeDefectCommandHandler.handle(command);
    }

    /**
     * 重新打开缺陷
     *
     * @param command 缺陷 ID 命令
     */
    public void reopenDefect(DefectIdCommand command) {
        log.info("重新打开缺陷：defectId={}", command.getDefectId());
        reopenDefectCommandHandler.handle(command);
    }
}
