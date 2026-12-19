package com.dwl.service.transaction;

import com.dwl.common.transaction.IndependentTransactionExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 独立事务执行器测试
 * <p>
 * 用 H2 内存库与真实事务管理器验证 TD-208 的根因：参与型事务内捕获唯一键冲突后继续写，
 * 提交时必然抛 UnexpectedRollbackException 并整批回滚；改由独立事务执行器承接冲突后，
 * 外层事务可以继续写入并正常提交
 *
 * @Author ByDWL
 */
@SpringJUnitConfig(IndependentTransactionExecutorTest.TxConfig.class)
class IndependentTransactionExecutorTest {

    @Autowired
    private ProbeWriter probeWriter;

    @Autowired
    private IndependentTransactionExecutor independentTransactionExecutor;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private DataSource dataSource;

    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void recreateTable() {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS tx_probe");
        jdbcTemplate.execute("CREATE TABLE tx_probe (id BIGINT AUTO_INCREMENT PRIMARY KEY, probe_value VARCHAR(64))");
    }

    @Test
    @DisplayName("参与型事务内捕获唯一键冲突后继续写，提交时整批回滚")
    void shouldRollbackWholeTransactionWhenConflictCaughtInside() {
        TransactionTemplate outer = new TransactionTemplate(transactionManager);

        assertThatThrownBy(() -> outer.execute(status -> {
            try {
                probeWriter.insert("冲突值");
            } catch (DuplicateKeyException ignored) {
                // 旧写法：事务内捕获冲突后继续处理
            }
            probeWriter.insert("后续写入");
            return null;
        })).isInstanceOf(UnexpectedRollbackException.class);

        assertThat(insertedValues()).isEmpty();
    }

    @Test
    @DisplayName("独立事务执行器隔离唯一键冲突，外层事务继续写入并提交")
    void shouldIsolateConflictByIndependentTransaction() {
        TransactionTemplate outer = new TransactionTemplate(transactionManager);

        outer.execute(status -> {
            try {
                independentTransactionExecutor.executeWithoutResult(() -> probeWriter.insert("冲突值"));
            } catch (DuplicateKeyException ignored) {
                // 冲突只回滚独立事务，外层可继续
            }
            probeWriter.insert("后续写入");
            return null;
        });

        assertThat(insertedValues()).containsExactly("后续写入");
    }

    @Test
    @DisplayName("独立事务内正常写入时返回动作结果并提交")
    void shouldCommitIndependentTransaction() {
        String value = independentTransactionExecutor.execute(() -> {
            probeWriter.insert("独立写入");
            return "ok";
        });

        assertThat(value).isEqualTo("ok");
        assertThat(insertedValues()).containsExactly("独立写入");
    }

    /**
     * 查询探针表已写入的值
     *
     * @return 写入值列表
     */
    private List<String> insertedValues() {
        return jdbcTemplate.queryForList("SELECT probe_value FROM tx_probe", String.class);
    }

    /**
     * 事务边界测试装配
     */
    @Configuration
    @EnableTransactionManagement
    static class TxConfig {

        /**
         * H2 内存数据源
         *
         * @return 数据源
         */
        @Bean
        public DataSource dataSource() {
            DriverManagerDataSource dataSource = new DriverManagerDataSource(
                    "jdbc:h2:mem:independent_tx;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
            dataSource.setDriverClassName("org.h2.Driver");
            return dataSource;
        }

        /**
         * 数据源事务管理器
         *
         * @param dataSource 数据源
         * @return 事务管理器
         */
        @Bean
        public PlatformTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }

        /**
         * 被测试的独立事务执行器
         *
         * @param transactionManager 事务管理器
         * @return 执行器
         */
        @Bean
        public IndependentTransactionExecutor independentTransactionExecutor(
                PlatformTransactionManager transactionManager) {
            return new IndependentTransactionExecutor(transactionManager);
        }

        /**
         * 参与型写入探针
         *
         * @param dataSource 数据源
         * @return 探针
         */
        @Bean
        public ProbeWriter probeWriter(DataSource dataSource) {
            return new ProbeWriter(dataSource);
        }
    }

    /**
     * 参与型写入探针
     * <p>
     * 模拟仓储 save：标注 REQUIRED 事务注解，加入调用方事务；写入值为「冲突值」时抛唯一键异常
     */
    static class ProbeWriter {

        private final JdbcTemplate jdbcTemplate;

        /**
         * 构造函数
         *
         * @param dataSource 数据源
         */
        ProbeWriter(DataSource dataSource) {
            this.jdbcTemplate = new JdbcTemplate(dataSource);
        }

        /**
         * 写入一行探针数据
         *
         * @param value 写入值，等于「冲突值」时抛唯一键冲突
         */
        @Transactional(rollbackFor = Exception.class)
        public void insert(String value) {
            jdbcTemplate.update("INSERT INTO tx_probe(probe_value) VALUES (?)", value);
            if ("冲突值".equals(value)) {
                throw new DuplicateKeyException("uk_tx_probe");
            }
        }
    }
}
