package com.dwl.service.quality.application.handler.defect;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import com.dwl.model.domain.quality.repository.DefectRecordRepository;
import com.dwl.service.quality.application.command.DefectIdCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 重新打开缺陷命令处理器
 * <p>
 * 流程：校验缺陷存在 -> 置为 reopened 并清空解决信息
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        重新打开缺陷命令处理器
        
        流程：校验缺陷存在 -> 置为 reopened 并清空解决信息
        """)
public class ReopenDefectCommandHandler {

    private final DefectRecordRepository defectRecordRepository;

    /**
     * 处理重新打开缺陷命令
     *
     * @param command 缺陷 ID 命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DefectIdCommand command) {
        DefectRecord defect = defectRecordRepository.findById(command.getDefectId());
        if (Objects.isNull(defect)) {
            throw new BusinessException(ErrorCode.DEFECT_NOT_FOUND);
        }
        defect.reopen();
        defectRecordRepository.save(defect);
        log.info("缺陷已重新打开：defectId={}，defectNo={}", defect.getId(), defect.getDefectNo());
    }
}
