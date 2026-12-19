package com.dwl.service.quality.application.service.defect;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.quality.application.command.CreateDefectCommand;
import com.dwl.service.quality.application.command.DefectIdCommand;
import com.dwl.service.quality.application.command.UpdateDefectCommand;
import com.dwl.service.quality.application.handler.defect.CreateDefectCommandHandler;
import com.dwl.service.quality.application.handler.defect.DefectPageQueryHandler;
import com.dwl.service.quality.application.handler.defect.DeleteDefectCommandHandler;
import com.dwl.service.quality.application.handler.defect.UpdateDefectCommandHandler;
import com.dwl.service.quality.application.query.DefectPageQuery;
import com.dwl.service.quality.application.vo.DefectVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 缺陷增删改查应用服务
 * <p>
 * 编排缺陷分页、录入、编辑和删除，供通用 CRUD 动作复用。
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        缺陷增删改查应用服务
        
        编排缺陷分页、录入、编辑和删除，供通用 CRUD 动作复用。
        """)
public class DefectCrudService implements ApplicationService {

    private final DefectPageQueryHandler defectPageQueryHandler;
    private final CreateDefectCommandHandler createDefectCommandHandler;
    private final UpdateDefectCommandHandler updateDefectCommandHandler;
    private final DeleteDefectCommandHandler deleteDefectCommandHandler;

    /**
     * 分页查询缺陷
     *
     * @param query 缺陷分页查询
     * @return 分页结果
     */
    public PageResult<DefectVO> pageDefects(DefectPageQuery query) {
        log.info("分页查询缺陷：reportId={}，status={}，severity={}",
                query.getReportId(), query.getStatus(), query.getSeverity());
        return defectPageQueryHandler.handle(query);
    }

    /**
     * 录入缺陷
     *
     * @param command 录入缺陷命令
     * @return 新建缺陷 ID
     */
    public Long createDefect(CreateDefectCommand command) {
        log.info("创建缺陷：severity={}，reportId={}", command.getSeverity(), command.getReportId());
        return createDefectCommandHandler.handle(command);
    }

    /**
     * 编辑缺陷
     *
     * @param command 编辑缺陷命令
     */
    public void updateDefect(UpdateDefectCommand command) {
        log.info("更新缺陷：defectId={}", command.getDefectId());
        updateDefectCommandHandler.handle(command);
    }

    /**
     * 删除缺陷
     *
     * @param command 缺陷 ID 命令
     */
    public void deleteDefect(DefectIdCommand command) {
        log.info("删除缺陷：defectId={}", command.getDefectId());
        deleteDefectCommandHandler.handle(command);
    }
}
