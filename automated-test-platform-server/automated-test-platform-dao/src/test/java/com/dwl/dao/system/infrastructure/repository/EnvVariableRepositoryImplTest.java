package com.dwl.dao.system.infrastructure.repository;

import com.dwl.dao.common.crypto.EnvVariableCipher;
import com.dwl.dao.system.mapper.envvariable.EnvVariableMapper;
import com.dwl.model.domain.system.repository.EnvVariableRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 环境变量仓储实现测试
 *
 * @Author ByDWL
 */
@ExtendWith(MockitoExtension.class)
class EnvVariableRepositoryImplTest {

    /**
     * 环境变量 Mapper
     */
    @Mock
    private EnvVariableMapper envVariableMapper;

    /**
     * 环境变量加解密器
     */
    @Mock
    private EnvVariableCipher envVariableCipher;

    /**
     * 被测仓储
     */
    @InjectMocks
    private EnvVariableRepositoryImpl repository;

    /**
     * 验证复活、加密与事务边界
     */
    @Test
    @DisplayName("复活敏感变量时先加密并回写原删除行")
    void shouldEncryptAndReviveDeletedVariable() throws NoSuchMethodException {
        when(envVariableMapper.selectDeletedIdByEnvIdAndKey(1L, "TOKEN")).thenReturn(99L);
        when(envVariableCipher.isEncrypted("明文")).thenReturn(false);
        when(envVariableCipher.encrypt("明文")).thenReturn("密文");

        Long result = repository.reviveDeleted(1L, "TOKEN", "明文", "令牌", true);

        assertThat(result).isEqualTo(99L);
        verify(envVariableMapper).reviveDeletedById(99L, "密文", "令牌", true);
        Method implementationMethod = EnvVariableRepositoryImpl.class.getMethod(
                "reviveDeleted", Long.class, String.class, String.class, String.class, Boolean.class);
        Transactional transactional = implementationMethod.getAnnotation(Transactional.class);
        assertThat(transactional).isNotNull();
        assertThat(transactional.rollbackFor()).containsExactly(Exception.class);
        Method domainMethod = EnvVariableRepository.class.getMethod(
                "reviveDeleted", Long.class, String.class, String.class, String.class, Boolean.class);
        assertThat(domainMethod.getAnnotation(Transactional.class)).isNull();
    }
}
