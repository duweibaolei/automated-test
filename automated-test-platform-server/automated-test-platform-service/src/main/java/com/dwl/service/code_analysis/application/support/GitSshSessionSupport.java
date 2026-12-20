package com.dwl.service.code_analysis.application.support;

import com.dwl.common.enums.system.CredentialType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.apache.sshd.common.NamedResource;
import org.apache.sshd.common.config.keys.FilePasswordProvider;
import org.apache.sshd.common.util.security.SecurityUtils;
import org.eclipse.jgit.api.TransportCommand;
import org.eclipse.jgit.transport.SshTransport;
import org.eclipse.jgit.transport.sshd.JGitKeyCache;
import org.eclipse.jgit.transport.sshd.SshdSessionFactory;
import org.eclipse.jgit.transport.sshd.SshdSessionFactoryBuilder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Git SSH 会话工厂支撑
 * <p>
 * 将平台配置的 SSH 私钥注入 JGit 传输命令；未配置凭证或内容不是私钥格式时回退 JGit 默认实现（读取本机 ~/.ssh）。
 *
 * @Author ByDWL
 */
@Slf4j
@Schema(description = """
        Git SSH 会话工厂支撑
        
        将平台配置的 SSH 私钥注入 JGit 传输命令；未配置凭证或内容不是私钥格式时回退 JGit 默认实现（读取本机 ~/.ssh）。
        """)
final class GitSshSessionSupport {

    /**
     * 私钥 PEM 头部标识
     */
    private static final String PRIVATE_KEY_MARKER = "PRIVATE KEY";

    /**
     * 工具类禁止实例化
     */
    private GitSshSessionSupport() {
    }

    /**
     * 构建 SSH 会话工厂
     *
     * @param repoUrl        仓库 URL
     * @param credentialType 凭证类型
     * @param credentialKey  凭证内容
     * @return SSH 会话工厂，不需要自定义私钥时返回 null
     */
    static SshdSessionFactory create(String repoUrl, String credentialType, String credentialKey) {
        if (!CredentialType.SSH_KEY.getCode().equals(credentialType)
                || Objects.isNull(credentialKey) || credentialKey.isBlank()) {
            return null;
        }
        if (!credentialKey.contains(PRIVATE_KEY_MARKER)) {
            log.warn("SSH 凭证内容不是私钥格式，回退使用本机 ~/.ssh：repoUrl={}", repoUrl);
            return null;
        }
        List<KeyPair> keyPairs = loadKeyPairs(repoUrl, credentialKey);
        if (keyPairs.isEmpty()) {
            log.warn("SSH 私钥未解析出密钥对，回退使用本机 ~/.ssh：repoUrl={}", repoUrl);
            return null;
        }
        File homeDir = new File(System.getProperty("user.home"));
        File sshDir = new File(homeDir, ".ssh");
        return new SshdSessionFactoryBuilder()
                .setHomeDirectory(homeDir)
                .setSshDirectory(sshDir)
                .setPreferredAuthentications("publickey")
                .setDefaultKeysProvider(dir -> keyPairs)
                .build(new JGitKeyCache());
    }

    /**
     * 为传输命令设置 SSH 会话工厂
     *
     * @param command    传输命令
     * @param sshFactory SSH 会话工厂，为 null 时不设置
     */
    static void apply(TransportCommand<?, ?> command, SshdSessionFactory sshFactory) {
        if (Objects.isNull(sshFactory)) {
            return;
        }
        command.setTransportConfigCallback(transport -> {
            if (transport instanceof SshTransport sshTransport) {
                sshTransport.setSshSessionFactory(sshFactory);
            }
        });
    }

    /**
     * 关闭 SSH 会话工厂
     *
     * @param sshFactory SSH 会话工厂，为 null 时忽略
     */
    static void close(SshdSessionFactory sshFactory) {
        if (Objects.nonNull(sshFactory)) {
            sshFactory.close();
        }
    }

    /**
     * 解析 SSH 私钥内容为密钥对
     *
     * @param repoUrl       仓库 URL
     * @param credentialKey SSH 私钥内容
     * @return 密钥对列表，解析失败时返回空列表
     */
    private static List<KeyPair> loadKeyPairs(String repoUrl, String credentialKey) {
        try (InputStream in = new ByteArrayInputStream(credentialKey.getBytes(StandardCharsets.UTF_8))) {
            Iterable<KeyPair> loaded = SecurityUtils.loadKeyPairIdentities(
                    null, NamedResource.ofName("ssh_key"), in, FilePasswordProvider.EMPTY);
            List<KeyPair> keyPairs = new ArrayList<>();
            if (Objects.nonNull(loaded)) {
                loaded.forEach(keyPairs::add);
            }
            return keyPairs;
        } catch (IOException | GeneralSecurityException e) {
            log.warn("SSH 私钥解析失败，回退使用本机 ~/.ssh：repoUrl={}，原因={}", repoUrl, e.getMessage());
            return List.of();
        }
    }
}
