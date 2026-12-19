package com.dwl.service.quality.application.handler.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.quality.FailureReason;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.quality.mapper.ManualFailureMarkMapper;
import com.dwl.dao.quality.mapper.ReportExecutionRelationMapper;
import com.dwl.dao.quality.mapper.TestReportMapper;
import com.dwl.model.domain.quality.entity.ManualFailureMark;
import com.dwl.model.domain.quality.entity.ReportExecutionRelation;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.quality.application.command.MarkFailureCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.common.DaoConstant.LIMIT_ONE;

/**
 * 手动标记失败原因命令处理器
 * <p>
 * 流程：校验报告 -> 校验失败原因 -> 校验执行记录属于该报告 -> 按执行记录覆盖写入标记
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        手动标记失败原因命令处理器
        
        流程：校验报告 -> 校验失败原因 -> 校验执行记录属于该报告 -> 按执行记录覆盖写入标记
        """)
public class MarkFailureCommandHandler {

    private final TestReportMapper testReportMapper;
    private final ReportExecutionRelationMapper reportExecutionRelationMapper;
    private final ManualFailureMarkMapper manualFailureMarkMapper;

    /**
     * 处理手动标记失败原因命令
     *
     * @param command 手动标记失败原因命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(MarkFailureCommand command) {
        if (Objects.isNull(testReportMapper.selectById(command.getReportId()))) {
            throw new BusinessException(ErrorCode.REPORT_NOT_FOUND);
        }
        if (!FailureReason.exists(command.getFailureReason())) {
            throw new BusinessException(ErrorCode.FAILURE_REASON_INVALID);
        }
        boolean inReport = reportExecutionRelationMapper.exists(
                new LambdaQueryWrapper<ReportExecutionRelation>()
                        .eq(ReportExecutionRelation::getReportId, command.getReportId())
                        .eq(ReportExecutionRelation::getExecutionId, command.getExecutionId()));
        if (!inReport) {
            throw new BusinessException(ErrorCode.REPORT_EXECUTION_NOT_FOUND);
        }

        Long markedBy = SecurityUtil.getCurrentUserId();
        ManualFailureMark existing = manualFailureMarkMapper.selectOne(
                new LambdaQueryWrapper<ManualFailureMark>()
                        .eq(ManualFailureMark::getExecutionId, command.getExecutionId())
                        .last(LIMIT_ONE));
        if (Objects.nonNull(existing)) {
            existing.updateReason(command.getFailureReason(), command.getDescription(), markedBy);
            manualFailureMarkMapper.updateById(existing);
            log.info("失败标记已更新：executionId={}，reason={}",
                    command.getExecutionId(), command.getFailureReason());
            return;
        }
        Long deletedId = manualFailureMarkMapper.selectAnyIdByExecutionId(command.getExecutionId());
        if (Objects.nonNull(deletedId)) {
            manualFailureMarkMapper.reviveAndUpdateById(deletedId, command.getFailureReason(),
                    command.getDescription(), markedBy);
            log.info("失败标记已恢复：executionId={}，markId={}，reason={}",
                    command.getExecutionId(), deletedId, command.getFailureReason());
            return;
        }
        ManualFailureMark mark = ManualFailureMark.create(command.getExecutionId(),
                command.getFailureReason(), command.getDescription(), markedBy);
        manualFailureMarkMapper.insert(mark);
        log.info("失败标记已创建：executionId={}，markId={}，reason={}",
                command.getExecutionId(), mark.getId(), command.getFailureReason());
    }
}
