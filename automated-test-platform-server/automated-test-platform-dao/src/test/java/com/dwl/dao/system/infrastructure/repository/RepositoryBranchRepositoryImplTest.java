package com.dwl.dao.system.infrastructure.repository;

import com.dwl.dao.system.mapper.gitrepository.RepositoryBranchMapper;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import com.dwl.model.domain.system.repository.RepositoryBranchRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;

/**
 * 仓库分支仓储实现测试
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class RepositoryBranchRepositoryImplTest {

    /**
     * 仓库分支 Mapper
     */
    @Mock
    private RepositoryBranchMapper repositoryBranchMapper;

    /**
     * 被测仓储
     */
    @InjectMocks
    private RepositoryBranchRepositoryImpl repository;

    /**
     * 验证替换顺序与事务边界
     */
    @Test
    @DisplayName("替换分支缓存时先清空旧分支再写入新分支并保留事务边界")
    void shouldReplaceBranchesInTransaction() throws NoSuchMethodException {
        RepositoryBranch branch = new RepositoryBranch();
        branch.setBranchName("main");

        repository.replaceByRepositoryId(7L, List.of(branch));

        assertThat(branch.getRepositoryId()).isEqualTo(7L);
        InOrder order = inOrder(repositoryBranchMapper);
        order.verify(repositoryBranchMapper).deleteByRepositoryIdPhysically(7L);
        order.verify(repositoryBranchMapper).insert(branch);
        Method implementationMethod = RepositoryBranchRepositoryImpl.class.getMethod(
                "replaceByRepositoryId", Long.class, List.class);
        Transactional transactional = implementationMethod.getAnnotation(Transactional.class);
        assertThat(transactional).isNotNull();
        assertThat(transactional.rollbackFor()).containsExactly(Exception.class);
        Method domainMethod = RepositoryBranchRepository.class.getMethod(
                "replaceByRepositoryId", Long.class, List.class);
        assertThat(domainMethod.getAnnotation(Transactional.class)).isNull();
    }
}
