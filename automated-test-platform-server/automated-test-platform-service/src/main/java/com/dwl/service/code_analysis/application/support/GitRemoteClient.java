package com.dwl.service.code_analysis.application.support;

import com.dwl.common.enums.system.CredentialType;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.FetchCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.LsRemoteCommand;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.PersonIdent;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.eclipse.jgit.transport.sshd.SshdSessionFactory;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.*;

/**
 * Git 远端查询客户端（JGit 实现）
 * <p>
 * 为本地轮询场景提供 ls-remote 与浅克隆 + log 能力，
 * 避免依赖外部 Git 平台 API，兼容 GitLab/GitHub/Gitee/Gitea 等。
 * 凭证按仓库配置透传，支持访问令牌与用户名密码两种 HTTP 鉴权方式；
 * SSH 场景优先使用平台配置的 SSH 私钥，未配置或非私钥格式时回退本机 ~/.ssh。
 *
 * @Author ByDWL
 */
@Slf4j
@Schema(description = """
        Git 远端查询客户端（JGit 实现）
        
        为本地轮询场景提供 ls-remote 与浅克隆 + log 能力，避免依赖外部 Git 平台 API，兼容 GitLab/GitHub/Gitee/Gitea 等。凭证按仓库配置透传，支持访问令牌与用户名密码两种 HTTP 鉴权方式；SSH 场景优先使用平台配置的 SSH 私钥，未配置或非私钥格式时回退本机 ~/.ssh。
        """)
public class GitRemoteClient {

    /** 提交时间格式化器（Webhook 兼容格式） */
    private static final DateTimeFormatter COMMIT_TIME_FORMATTER =
            DateTimeFormatter.ofPattern(COMMIT_TIME_PATTERN);

    /** 仓库工作根目录 */
    private final String workDir;

    /** fetch 超时秒数 */
    private final int fetchTimeoutSeconds;

    /**
     * 构造函数
     *
     * @param workDir             裸仓库工作根目录
     * @param fetchTimeoutSeconds fetch 超时秒数
     */
    public GitRemoteClient(String workDir, int fetchTimeoutSeconds) {
        this.workDir = workDir;
        this.fetchTimeoutSeconds = fetchTimeoutSeconds;
    }

    /**
     * 快速查询远端分支头部提交哈希
     * <p>
     * 走 ls-remote，无需 clone/fetch，最快拿到分支 -> commit 映射。
     *
     * @param repoUrl        仓库 URL
     * @param credentialType 凭证类型
     * @param credentialKey  凭证内容
     * @return 分支名到最新 commit hash 的有序映射
     * @throws GitAPIException Git API 调用失败
     */
    public Map<String, String> fetchBranchHeads(String repoUrl, String credentialType, String credentialKey)
            throws GitAPIException {
        Map<String, String> heads = new LinkedHashMap<>();
        SshdSessionFactory sshFactory = GitSshSessionSupport.create(repoUrl, credentialType, credentialKey);
        try {
            LsRemoteCommand ls = Git.lsRemoteRepository()
                    .setHeads(true)
                    .setTags(false)
                    .setRemote(repoUrl)
                    .setCredentialsProvider(buildCredentialsProvider(repoUrl, credentialType, credentialKey))
                    .setTimeout(fetchTimeoutSeconds);
            GitSshSessionSupport.apply(ls, sshFactory);
            for (Ref ref : ls.call()) {
                String name = ref.getName();
                // 远端分支引用 refs/heads/main 去除前缀后得到分支名 main
                String branch = name.startsWith("refs/heads/") ? name.substring(11) : name;
                heads.put(branch, ref.getObjectId().getName());
            }
            return heads;
        } finally {
            GitSshSessionSupport.close(sshFactory);
        }
    }

    /**
     * 获取指定分支的新提交列表
     * <p>
     * 内部维护裸仓库做 fetch + log，避免每次完整 clone。
     *
     * @param repoUrl        仓库 URL
     * @param credentialType 凭证类型
     * @param credentialKey  凭证内容
     * @param branch         目标分支
     * @param sinceHash      起始 commit hash（不含）；null 时返回分支最新一次提交
     * @param maxCount       最大返回数量
     * @return 从旧到新排列的提交 DTO 列表
     * @throws IOException     仓库读写失败
     * @throws GitAPIException Git API 调用失败
     */
    public List<GitWebhookDTO> listNewCommits(String repoUrl, String credentialType,
                                              String credentialKey, String branch,
                                              String sinceHash, int maxCount)
            throws IOException, GitAPIException {
        SshdSessionFactory sshFactory = GitSshSessionSupport.create(repoUrl, credentialType, credentialKey);
        try {
            Path bareDir = ensureBareDir(repoUrl);
            try (Git git = openOrInitBareRepo(bareDir, repoUrl, credentialType, credentialKey, sshFactory)) {
                // 先 fetch 最新代码
                FetchCommand fetch = git.fetch()
                        .setCredentialsProvider(buildCredentialsProvider(repoUrl, credentialType, credentialKey))
                        .setTimeout(fetchTimeoutSeconds);
                GitSshSessionSupport.apply(fetch, sshFactory);
                fetch.call();
                return collectCommits(git, repoUrl, branch, sinceHash, maxCount);
            }
        } finally {
            GitSshSessionSupport.close(sshFactory);
        }
    }

    /**
     * 解析远端分支并收集指定范围内的提交
     *
     * @param git      已打开的裸仓库
     * @param repoUrl  仓库 URL
     * @param branch   目标分支
     * @param sinceHash 起始 commit hash（不含）
     * @param maxCount 最大返回数量
     * @return 从旧到新排列的提交 DTO 列表
     * @throws IOException 仓库读取失败
     */
    private List<GitWebhookDTO> collectCommits(Git git, String repoUrl, String branch, String sinceHash, int maxCount)
            throws IOException {
        // 确定日志范围
        String remoteBranch = "refs/remotes/origin/" + branch;
        ObjectId branchHead = git.getRepository().resolve(remoteBranch);
        if (Objects.isNull(branchHead)) {
            log.warn("远端分支不存在或尚未 fetch：repoUrl={}，branch={}", repoUrl, branch);
            return List.of();
        }
        List<GitWebhookDTO> results = new ArrayList<>();
        try (RevWalk revWalk = new RevWalk(git.getRepository())) {
            revWalk.markStart(revWalk.parseCommit(branchHead));
            revWalk.sort(org.eclipse.jgit.revwalk.RevSort.REVERSE); // 从旧到新
            // 如果 sinceHash 不为空，标记为排除边界
            if (Objects.nonNull(sinceHash) && !sinceHash.isBlank()) {
                ObjectId since = git.getRepository().resolve(sinceHash);
                if (Objects.nonNull(since)) {
                    revWalk.markUninteresting(revWalk.parseCommit(since));
                }
            }
            int count = 0;
            for (RevCommit commit : revWalk) {
                if (count >= maxCount) {
                    break;
                }
                results.add(toWebhookDTO(commit, branch));
                count++;
            }
        }
        return results;
    }

    /**
     * 确保裸仓库目录存在
     *
     * @param repoUrl 仓库 URL
     * @return 裸仓库路径
     * @throws IOException 创建目录失败
     */
    private Path ensureBareDir(String repoUrl) throws IOException {
        Path root = Paths.get(workDir);
        Files.createDirectories(root);
        String safeName = GIT_BARE_REPO_PREFIX + Integer.toHexString(repoUrl.hashCode());
        return root.resolve(safeName);
    }

    /**
     * 打开或初始化裸仓库
     *
     * @param bareDir        裸仓库路径
     * @param repoUrl        远端 URL
     * @param credentialType 凭证类型
     * @param credentialKey  凭证内容
     * @param sshFactory     SSH 会话工厂，为 null 时走 JGit 默认实现
     * @return Git 实例
     * @throws IOException     读写失败
     * @throws GitAPIException Git 初始化失败
     */
    private Git openOrInitBareRepo(Path bareDir, String repoUrl, String credentialType, String credentialKey,
                                   SshdSessionFactory sshFactory)
            throws IOException, GitAPIException {
        File dir = bareDir.toFile();
        if (Files.exists(bareDir.resolve("HEAD"))) {
            // 已存在，直接打开
            FileRepositoryBuilder builder = new FileRepositoryBuilder();
            builder.setGitDir(dir).setMustExist(true);
            return new Git(builder.build());
        }
        // 新建裸仓库并添加远端
        Git git = Git.init().setBare(true).setDirectory(dir).call();
        try {
            git.remoteAdd()
                    .setName("origin")
                    .setUri(new org.eclipse.jgit.transport.URIish(repoUrl))
                    .call();
        } catch (URISyntaxException e) {
            throw new GitAPIException("无效的仓库地址：" + repoUrl, e) {
            };
        }
        // 首次 fetch 建立远端追踪分支
        FetchCommand fetch = git.fetch()
                .setCredentialsProvider(buildCredentialsProvider(repoUrl, credentialType, credentialKey))
                .setTimeout(fetchTimeoutSeconds);
        GitSshSessionSupport.apply(fetch, sshFactory);
        fetch.call();
        return git;
    }

    /**
     * 组装凭证提供器
     *
     * @param repoUrl        仓库 URL
     * @param credentialType 凭证类型
     * @param credentialKey  凭证内容
     * @return JGit 凭证提供器，无需鉴权时返回 null
     */
    private CredentialsProvider buildCredentialsProvider(String repoUrl, String credentialType, String credentialKey) {
        if (Objects.isNull(credentialKey) || credentialKey.isBlank()) {
            return null;
        }
        String type = Objects.isNull(credentialType) ? "" : credentialType;
        if (CredentialType.ACCESS_TOKEN.getCode().equals(type)) {
            // HTTP 访问令牌：用户名填 x-access-token 或 oauth2，密码填令牌
            return new UsernamePasswordCredentialsProvider("oauth2", credentialKey);
        }
        if (CredentialType.USERNAME_PASSWORD.getCode().equals(type)) {
            // 用户名密码格式约定为 "username:password"
            int idx = credentialKey.indexOf(':');
            if (idx > 0) {
                return new UsernamePasswordCredentialsProvider(
                        credentialKey.substring(0, idx), credentialKey.substring(idx + 1));
            }
            return null;
        }
        // SSH 与其他类型：私钥由 SshdSessionFactory 注入，此处不提供 HTTP 凭证
        return null;
    }

    /**
     * RevCommit 转 GitWebhookDTO
     *
     * @param commit JGit RevCommit
     * @param branch 分支名
     * @return Webhook DTO
     */
    private GitWebhookDTO toWebhookDTO(RevCommit commit, String branch) {
        PersonIdent author = commit.getAuthorIdent();
        long commitTimeMillis = (long) commit.getCommitTime() * 1000L;
        LocalDateTime commitTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(commitTimeMillis), ZoneId.systemDefault());

        GitWebhookDTO dto = new GitWebhookDTO();
        dto.setCommitHash(commit.getName());
        dto.setBranch(branch);
        dto.setAuthorName(Objects.nonNull(author) ? author.getName() : UNKNOWN_AUTHOR_NAME);
        dto.setAuthorEmail(Objects.nonNull(author) ? author.getEmailAddress() : null);
        dto.setCommitMessage(commit.getFullMessage().trim());
        dto.setCommitTime(commitTime.format(COMMIT_TIME_FORMATTER));
        dto.setAdditions(0);
        dto.setDeletions(0);
        dto.setChangedFiles(0);
        return dto;
    }
}
