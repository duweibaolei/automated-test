package com.dwl.service.system.application.handler.gitrepository;

import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.system.CredentialType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import com.dwl.service.system.application.command.gitrepository.CreateGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.UpdateGitRepositoryCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.dwl.service.system.application.handler.gitrepository.command.CreateGitRepositoryCommandHandler;
import com.dwl.service.system.application.handler.gitrepository.command.UpdateGitRepositoryCommandHandler;

/**
 * Git 仓库认证方式测试
 * <p>
 * 前端认证方式取值曾与后端枚举不一致（ssh/token/password），导致创建仓库固定返回 400。
 * 本测试固定后端接受的编码，并覆盖创建、编辑认证方式与启停，以及旧码入参必须拒绝。
 *
 * @Author ByDWL
 */
class CredentialTypeTest {

    /**
     * 前端表单当前可选的三种认证方式
     */
    private static final String[] SUPPORTED_TYPES = {"ssh_key", "access_token", "username_password"};

    /**
     * 仓库 ID
     */
    private static final Long REPO_ID = 1L;

    private final GitRepositoryRepository gitRepositoryRepository = mock(GitRepositoryRepository.class);

    private final CreateGitRepositoryCommandHandler createHandler =
            new CreateGitRepositoryCommandHandler(gitRepositoryRepository);

    private final UpdateGitRepositoryCommandHandler updateHandler =
            new UpdateGitRepositoryCommandHandler(gitRepositoryRepository);

    /**
     * 后端枚举编码应包含前端表单使用的三种认证方式及其他可选编码
     */
    @Test
    void shouldExposeExpectedCredentialCodes() {
        List<String> codes = Arrays.stream(CredentialType.values()).map(CredentialType::getCode).toList();

        assertThat(codes).containsExactlyInAnyOrder(
                "access_token", "username_password", "ssh_key",
                "signature_key", "certificate", "oauth2_client");
        assertThat(codes).contains(SUPPORTED_TYPES);
    }

    /**
     * 三种认证方式均可创建仓库
     *
     * @param credentialType 认证方式编码
     */
    @ParameterizedTest
    @ValueSource(strings = {"ssh_key", "access_token", "username_password"})
    void shouldCreateRepositoryWithSupportedCredentialType(String credentialType) {
        createHandler.handle(createCommand(credentialType));

        GitRepository saved = captureSaved();
        assertThat(saved.getCredentialType()).isEqualTo(credentialType);
        assertThat(saved.getCredentialKey()).isEqualTo("v1:encrypted-credential");
        assertThat(saved.getStatus()).isEqualTo(EnableStatus.ENABLED.getValue());
    }

    /**
     * 三种认证方式均可编辑，认证密钥留空时保留原值
     *
     * @param credentialType 认证方式编码
     */
    @ParameterizedTest
    @ValueSource(strings = {"ssh_key", "access_token", "username_password"})
    void shouldUpdateCredentialTypeWithSupportedCode(String credentialType) {
        when(gitRepositoryRepository.findById(REPO_ID)).thenReturn(existingRepository());

        UpdateGitRepositoryCommand command = new UpdateGitRepositoryCommand();
        command.set("repoId", REPO_ID);
        command.set(GitRepository::getCredentialType, credentialType);
        updateHandler.handle(command);

        GitRepository saved = captureSaved();
        assertThat(saved.getCredentialType()).isEqualTo(credentialType);
        assertThat(saved.getCredentialKey()).isEqualTo("v1:encrypted-credential");
    }

    /**
     * 三种认证方式的仓库均可禁用后再启用
     *
     * @param credentialType 认证方式编码
     */
    @ParameterizedTest
    @ValueSource(strings = {"ssh_key", "access_token", "username_password"})
    void shouldToggleStatusWithSupportedCredentialType(String credentialType) {
        when(gitRepositoryRepository.findById(REPO_ID)).thenReturn(existingRepository(credentialType));
        // 聚合根是同一实例，需在保存时记录状态快照
        List<Integer> savedStatuses = new ArrayList<>();
        when(gitRepositoryRepository.save(any())).thenAnswer(invocation -> {
            GitRepository saved = invocation.getArgument(0);
            savedStatuses.add(saved.getStatus());
            return saved;
        });

        updateHandler.handle(statusCommand(EnableStatus.DISABLED.getValue()));
        updateHandler.handle(statusCommand(EnableStatus.ENABLED.getValue()));

        assertThat(savedStatuses)
                .containsExactly(EnableStatus.DISABLED.getValue(), EnableStatus.ENABLED.getValue());
        assertThat(gitRepositoryRepository.findById(REPO_ID).getCredentialType()).isEqualTo(credentialType);
    }

    /**
     * 旧版认证方式编码创建仓库时返回 400
     *
     * @param credentialType 旧版认证方式编码
     */
    @ParameterizedTest
    @ValueSource(strings = {"ssh", "token", "password"})
    void shouldRejectLegacyCredentialTypeOnCreate(String credentialType) {
        assertThatThrownBy(() -> createHandler.handle(createCommand(credentialType)))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> assertBadRequest((BusinessException) error));
        verify(gitRepositoryRepository, never()).save(any());
    }

    /**
     * 旧版认证方式编码编辑仓库时返回 400
     *
     * @param credentialType 旧版认证方式编码
     */
    @ParameterizedTest
    @ValueSource(strings = {"ssh", "token", "password"})
    void shouldRejectLegacyCredentialTypeOnUpdate(String credentialType) {
        when(gitRepositoryRepository.findById(REPO_ID)).thenReturn(existingRepository());

        UpdateGitRepositoryCommand command = new UpdateGitRepositoryCommand();
        command.set("repoId", REPO_ID);
        command.set(GitRepository::getCredentialType, credentialType);

        assertThatThrownBy(() -> updateHandler.handle(command))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> assertBadRequest((BusinessException) error));
        verify(gitRepositoryRepository, never()).save(any());
    }

    /**
     * 断言业务异常为 400
     *
     * @param exception 业务异常
     */
    private void assertBadRequest(BusinessException exception) {
        assertThat(exception.getCode()).isEqualTo(ErrorCode.BAD_REQUEST.getCode());
        assertThat(exception.getMessage()).isEqualTo("认证方式不合法");
    }

    /**
     * 构造创建仓库命令
     *
     * @param credentialType 认证方式编码
     * @return 创建命令
     */
    private CreateGitRepositoryCommand createCommand(String credentialType) {
        CreateGitRepositoryCommand command = new CreateGitRepositoryCommand();
        command.set(GitRepository::getRepoName, "automated-test-platform");
        command.set(GitRepository::getRepoUrl, "git@github.com:duweibaolei/automated-test.git");
        command.set(GitRepository::getBranchDefault, "master");
        command.set(GitRepository::getCredentialType, credentialType);
        command.set(GitRepository::getCredentialKey, "v1:encrypted-credential");
        return command;
    }

    /**
     * 构造启停命令
     *
     * @param status 目标状态
     * @return 更新命令
     */
    private UpdateGitRepositoryCommand statusCommand(Integer status) {
        UpdateGitRepositoryCommand command = new UpdateGitRepositoryCommand();
        command.set("repoId", REPO_ID);
        command.set(GitRepository::getStatus, status);
        return command;
    }

    /**
     * 构造已存在的仓库聚合根
     *
     * @return 已存在的仓库
     */
    private GitRepository existingRepository() {
        return existingRepository("ssh_key");
    }

    /**
     * 构造指定认证方式的已存在仓库
     *
     * @param credentialType 认证方式编码
     * @return 已存在的仓库
     */
    private GitRepository existingRepository(String credentialType) {
        GitRepository repository = GitRepository.create("automated-test-platform",
                "git@github.com:duweibaolei/automated-test.git", "master",
                credentialType, "v1:encrypted-credential");
        repository.setId(REPO_ID);
        return repository;
    }

    /**
     * 取出保存的仓库
     *
     * @return 保存的仓库
     */
    private GitRepository captureSaved() {
        ArgumentCaptor<GitRepository> captor = ArgumentCaptor.forClass(GitRepository.class);
        verify(gitRepositoryRepository).save(captor.capture());
        return captor.getValue();
    }
}
