package com.dwl.service.quality.application.handler.defect;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.quality.DefectSeverity;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import com.dwl.model.domain.quality.repository.DefectRecordRepository;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.quality.application.command.CreateDefectCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.quality.QualityConstant.INVALID_SEVERITY_MESSAGE;

/**
 * 录入缺陷命令处理器
 * <p>
 * 流程：校验严重等级 -> 生成缺陷编号 -> 以当前登录用户为录入人创建 open 缺陷
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        录入缺陷命令处理器
        
        流程：校验严重等级 -> 生成缺陷编号 -> 以当前登录用户为录入人创建 open 缺陷
        """)
public class CreateDefectCommandHandler {

    private final DefectRecordRepository defectRecordRepository;

    /**
     * 处理录入缺陷命令
     *
     * @param command 录入缺陷命令
     * @return 新建缺陷 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateDefectCommand command) {
        if (Objects.isNull(DefectSeverity.fromCode(command.getSeverity()))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, INVALID_SEVERITY_MESSAGE);
        }
        DefectRecord defect = DefectRecord.create(
                defectRecordRepository.nextDefectNo(), command.getDefectTitle(), command.getSeverity(),
                command.getDescription(), command.getExecutionId(), command.getCaseId(),
                command.getCommitId(), command.getReportId(), SecurityUtil.getCurrentUserId());
        defectRecordRepository.save(defect);
        log.info("缺陷已创建：defectId={}，defectNo={}", defect.getId(), defect.getDefectNo());
        return defect.getId();
    }
}
