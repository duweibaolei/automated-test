package com.dwl.service.code_analysis.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.code_analysis.application.command.analysis.GitWebhookCommand;
import com.dwl.service.code_analysis.application.handler.webhook.GitWebhookCommandHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Git Webhook 应用服务
 * <p>
 * 代码分析域 Webhook 的应用服务入口，Controller 唯一依赖的对象
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        Git Webhook 应用服务
        
        代码分析域 Webhook 的应用服务入口，Controller 唯一依赖的对象
        """)
public class GitWebhookApplicationService implements ApplicationService {

    /** 协作依赖：{@link GitWebhookCommandHandler} */
    private final GitWebhookCommandHandler gitWebhookCommandHandler;

    /**
     * 接收 Git Webhook 推送
     *
     * @param command Webhook 接收命令
     * @return 分析 ID
     */
    public Long receive(GitWebhookCommand command) {
        log.info("接收 Git Webhook：repoId={}", command.getRepoId());
        return gitWebhookCommandHandler.handle(command);
    }
}
