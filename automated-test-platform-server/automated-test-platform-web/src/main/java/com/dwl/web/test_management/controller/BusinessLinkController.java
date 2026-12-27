package com.dwl.web.test_management.controller;

import com.dwl.common.audit.AuditLog;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.result.R;
import com.dwl.service.test_management.application.command.link.RebuildBusinessLinkCommand;
import com.dwl.service.test_management.application.service.BusinessLinkApplicationService;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 业务链路专有动作提供器
 * <p>
 * 列表、创建、更新和删除由通用 CRUD 动作处理，本类只保留按变更分析重建节点的专有动作。
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "业务链路专有动作", description = """
        业务链路专有动作提供器
        
        列表、创建、更新和删除由通用 CRUD 动作处理，本类只保留按变更分析重建节点的专有动作。
        """)
public class BusinessLinkController implements ApiActionProvider {

    /** 协作依赖：{@link BusinessLinkApplicationService} */
    private final BusinessLinkApplicationService businessLinkApplicationService;

    /**
     * 按变更分析重建业务链路节点
     *
     * @param id      链路 ID
     * @param command 重建命令
     * @return 同步后的节点数量
     */
    @ApiAction("rebuildBusinessLink")
    @PreAuthorize(PermissionConstant.HAS_CASE_WRITE)
    @AuditLog(module = "test_management", action = "link_rebuild", targetType = "business_link")
    @Operation(summary = "按变更分析重建业务链路")
    public R<Integer> rebuildBusinessLink(
            @AuditTargetId @RequestParam Long id,
            @Valid RebuildBusinessLinkCommand command) {
        command.setLinkId(id);
        return R.ok(businessLinkApplicationService.rebuild(command));
    }
}
