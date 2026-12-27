package com.dwl.web.code_analysis.controller;

import com.dwl.common.result.R;
import com.dwl.service.code_analysis.application.command.analysis.GitWebhookCommand;
import com.dwl.service.code_analysis.application.service.GitWebhookApplicationService;
import com.dwl.web.action.ApiAction;
import com.dwl.web.action.ApiActionProvider;
import com.dwl.web.action.ApiDomain;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Git Webhook 控制器
 * <p>
 * 接收 Git 服务端的推送回调，使用 HMAC 签名鉴权，不走 JWT
 * 因此该路径已在 SecurityConfig 白名单中放行
 *
 * @Author ByDWL
 */
@ApiDomain
@RequiredArgsConstructor
@Tag(name = "Git Webhook", description = """
        Git Webhook 控制器
        
        接收 Git 服务端的推送回调，使用 HMAC 签名鉴权，不走 JWT
        因此该路径已在 SecurityConfig 白名单中放行
        """)
public class GitWebhookController implements ApiActionProvider {

    /** 协作依赖：{@link GitWebhookApplicationService} */
    private final GitWebhookApplicationService gitWebhookApplicationService;

    /**
     * 接收 Git 推送事件
     *
     * @param repoId    仓库 ID
     * @param signature HMAC-SHA256 签名
     * @param rawBody   原始请求体
     * @return 分析 ID，以字符串返回避免雪花 ID 在 JS 端丢精度
     */
    @ApiAction(value = "gitWebhook.receive", open = true)
    @Operation(summary = "接收 Git 推送事件", description = "校验 HMAC 签名后接收 Git 推送事件并触发变更分析")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "处理成功"),
            @ApiResponse(responseCode = "401", description = "签名校验失败"),
            @ApiResponse(responseCode = "500", description = "仓库不存在或未配置签名密钥")
    })
    public R<String> receive(
            @RequestParam Long repoId,
            @RequestHeader("X-ATP-Signature") String signature,
            @RequestBody String rawBody) {
        GitWebhookCommand command = GitWebhookCommand.builder()
                .repoId(repoId)
                .signature(signature)
                .rawBody(rawBody)
                .build();
        return R.ok(String.valueOf(gitWebhookApplicationService.receive(command)));
    }
}
