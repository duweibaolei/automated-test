package com.dwl.web.quality.controller;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.R;
import com.dwl.service.quality.application.command.DefectIdCommand;
import com.dwl.service.quality.application.service.defect.DefectLifecycleService;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;

import static com.dwl.common.constant.common.ActionConstant.TRANSITION;

/**
 * 缺陷状态流转动作提供器
 * <p>
 * 分页、录入、编辑和删除由通用 CRUD 动作处理，解决、关闭和重新打开合并为统一流转动作。
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "缺陷状态流转", description = """
        缺陷状态流转动作提供器
        
        分页、录入、编辑和删除由通用 CRUD 动作处理，解决、关闭和重新打开合并为统一流转动作。
        """)
public class DefectController implements ApiActionProvider {

    /** 协作依赖：{@link DefectLifecycleService} */
    private final DefectLifecycleService defectLifecycleService;

    /**
     * 执行缺陷状态流转
     *
     * @param id        缺陷 ID
     * @param operation 操作类型：resolve、close、reopen
     * @return 空响应
     */
    // 待迁移：注解值因编译期常量限制暂保持 ActionConstant.TRANSITION
    @ApiAction(TRANSITION)
    @PreAuthorize(PermissionConstant.HAS_REPORT_WRITE)
    @Operation(summary = "缺陷状态流转")
    public R<Void> transition(@RequestParam Long id, @RequestParam String operation) {
        DefectIdCommand command = new DefectIdCommand(id);
        switch (operation) {
            case "resolve" -> defectLifecycleService.resolveDefect(command);
            case "close" -> defectLifecycleService.closeDefect(command);
            case "reopen" -> defectLifecycleService.reopenDefect(command);
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的缺陷流转操作：" + operation);
        }
        return R.ok();
    }
}
