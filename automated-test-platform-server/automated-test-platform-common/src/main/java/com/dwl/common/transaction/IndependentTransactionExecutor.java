package com.dwl.common.transaction;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * 独立事务执行器
 * <p>
 * 在调用方事务之外新开一个物理事务执行写入：内层异常只回滚内层事务，不会把外层事务标记为
 * rollback-only，调用方可以在事务之外按异常类型决定重试、跳过或翻译成业务异常。
 * 用于「唯一键冲突后仍要继续处理其他数据」的场景，替代在事务内捕获数据访问异常后继续写的写法
 *
 * @Author ByDWL
 */
@Component
public class IndependentTransactionExecutor {

    /**
     * 独立事务模板，传播行为固定为 REQUIRES_NEW
     */
    private final TransactionTemplate transactionTemplate;

    /**
     * 构造函数
     *
     * @param transactionManager 平台事务管理器
     */
    public IndependentTransactionExecutor(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * 在独立事务中执行并返回结果
     *
     * @param action 事务内的动作
     * @param <T>    返回类型
     * @return 动作结果
     */
    public <T> T execute(Supplier<T> action) {
        return transactionTemplate.execute(status -> action.get());
    }

    /**
     * 在独立事务中执行无返回值动作
     *
     * @param action 事务内的动作
     */
    public void executeWithoutResult(Runnable action) {
        transactionTemplate.executeWithoutResult(status -> action.run());
    }
}
