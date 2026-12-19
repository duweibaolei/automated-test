package com.dwl.service.quality.application.handler.defect;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.quality.repository.DefectRecordRepository;
import com.dwl.service.quality.application.command.DefectIdCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除缺陷命令处理器
 * <p>
 * 流程：校验缺陷存在 -> 逻辑删除
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        删除缺陷命令处理器
        
        流程：校验缺陷存在 -> 逻辑删除
        """)
public class DeleteDefectCommandHandler {

    private final DefectRecordRepository defectRecordRepository;

    /**
     * 处理删除缺陷命令
     *
     * @param command 缺陷 ID 命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DefectIdCommand command) {
        if (Objects.isNull(defectRecordRepository.findById(command.getDefectId()))) {
            throw new BusinessException(ErrorCode.DEFECT_NOT_FOUND);
        }
        defectRecordRepository.deleteById(command.getDefectId());
        log.info("缺陷已删除：defectId={}", command.getDefectId());
    }
}
