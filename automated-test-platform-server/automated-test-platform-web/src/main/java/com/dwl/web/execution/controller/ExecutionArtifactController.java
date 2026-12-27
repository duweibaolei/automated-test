package com.dwl.web.execution.controller;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.R;
import com.dwl.model.domain.execution.port.execution.ArtifactContent;
import com.dwl.service.execution.application.service.task.TaskExecutionApplicationService;
import com.dwl.service.execution.application.vo.artifact.ArtifactUrlVO;
import com.dwl.service.execution.config.ExecutionProperties;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Objects;

import static com.dwl.common.constant.common.ActionConstant.*;
import static com.dwl.common.constant.execution.ExecutionConstant.ARTIFACT_CONTENT_EMPTY_MESSAGE;
import static com.dwl.common.constant.system.SecurityConstant.EXEC_NODE_TOKEN_HEADER;

/**
 * 执行产物控制器
 * <p>
 * 节点上传截图/录像，前端按 UUID 存储键直连读取；上传使用节点共享令牌校验，
 * 读取路径只接受白名单格式的存储键，不需要 JWT
 *
 * @Author ByDWL
 */
@Slf4j
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "执行产物", description = """
        执行产物控制器
        
        节点上传截图/录像，前端按 UUID 存储键直连读取；上传使用节点共享令牌校验，
        读取路径只接受白名单格式的存储键，不需要 JWT
        """)
public class ExecutionArtifactController implements ApiActionProvider {

    /** 协作依赖：{@link TaskExecutionApplicationService} */
    private final TaskExecutionApplicationService taskExecutionApplicationService;
    /** 协作依赖：{@link ExecutionProperties} */
    private final ExecutionProperties executionProperties;

    /**
     * 上传执行产物
     *
     * @param id    执行记录 ID
     * @param token 节点共享令牌
     * @param kind  产物类型：screenshot 或 video
     * @param file  产物文件
     * @return 产物地址
     * @throws IOException 读取上传内容失败
     */
    @ApiAction(value = ARTIFACT_UPLOAD, open = true)
    @Operation(summary = "上传执行产物", description = "执行节点上传截图或录像，需携带 X-Exec-Node-Token；类型非法或内容为空返回 3012")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "上传成功"),
            @ApiResponse(responseCode = "403", description = "节点令牌无效")
    })
    public R<ArtifactUrlVO> upload(
            @RequestParam Long id,
            @RequestHeader(value = EXEC_NODE_TOKEN_HEADER, required = false) String token,
            @RequestParam("kind") String kind,
            @RequestParam("file") MultipartFile file) throws IOException {
        String nodeToken = executionProperties.getArtifact().getNodeToken();
        if (Objects.isNull(nodeToken) || nodeToken.isBlank() || !nodeToken.equals(token)) {
            log.warn("执行产物上传被拒绝，节点令牌无效：executionId={}", id);
            throw new BusinessException(ErrorCode.FORBIDDEN, "节点令牌无效");
        }
        if (Objects.isNull(file) || file.isEmpty()) {
            throw new BusinessException(ErrorCode.EXECUTION_ARTIFACT_INVALID, ARTIFACT_CONTENT_EMPTY_MESSAGE);
        }
        return R.ok(taskExecutionApplicationService.storeArtifact(
                id, kind, file.getOriginalFilename(), file.getBytes()));
    }

    /**
     * 读取执行产物
     *
     * @param storageKey 存储键
     * @return 产物内容
     */
    @ApiAction(value = ARTIFACT_DOWNLOAD, open = true)
    @Operation(summary = "读取执行产物", description = "按 UUID 存储键直连读取截图或录像；键格式非法或文件不存在返回 404")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "读取成功"),
            @ApiResponse(responseCode = "404", description = "产物不存在或键非法")
    })
    public ResponseEntity<Resource> download(
            @RequestParam(STORAGE_KEY_PARAM) String storageKey) {
        ArtifactContent artifact;
        try {
            artifact = taskExecutionApplicationService.loadArtifact(storageKey);
        } catch (BusinessException e) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(artifact.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000, immutable")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + storageKey + "\"")
                .body(new FileSystemResource(artifact.path()));
    }
}
