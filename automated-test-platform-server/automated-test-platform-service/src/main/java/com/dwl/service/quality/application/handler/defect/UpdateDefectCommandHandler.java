package com.dwl.service.quality.application.handler.defect;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.quality.DefectSeverity;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import com.dwl.model.domain.quality.repository.DefectRecordRepository;
import com.dwl.service.quality.application.command.UpdateDefectCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.quality.QualityConstant.INVALID_SEVERITY_MESSAGE;

/**
 * 编辑缺陷命令处理器
 * <p>
 * 流程：校验缺陷存在 -> 校验严重等级 -> 更新标题、等级与描述
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        编辑缺陷命令处理器
        
        流程：校验缺陷存在 -> 校验严重等级 -> 更新标题、等级与描述
        """)
public class UpdateDefectCommandHandler {

    private final DefectRecordRepository defectRecordRepository;

    /**
     * 处理编辑缺陷命令
     *
     * @param command 编辑缺陷命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateDefectCommand command) {
        DefectRecord defect = defectRecordRepository.findById(command.getDefectId());
        if (Objects.isNull(defect)) {
            throw new BusinessException(ErrorCode.DEFECT_NOT_FOUND);
        }
        if (Objects.isNull(DefectSeverity.fromCode(command.getSeverity()))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, INVALID_SEVERITY_MESSAGE);
        }
        defect.setDefectTitle(command.getDefectTitle());
        defect.setSeverity(command.getSeverity());
        defect.setDescription(command.getDescription());
        defectRecordRepository.save(defect);
        log.info("缺陷已更新：defectId={}，defectNo={}", defect.getId(), defect.getDefectNo());
    }
}
