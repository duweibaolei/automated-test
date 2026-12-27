package com.dwl.mq.support;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * MQ 消息事务时机支持
 * <p>
 * 统一「事务提交后再发送」的口径：事务激活时把发送动作注册到提交后回调，
 * 无事务时立即执行。执行指令与领域事件两类消息共用本工具，
 * 避免两份注册实现各自演化；发送失败的处理策略（静默记日志或入补发队列）
 * 由调用方在动作内部决定
 *
 * @Author ByDWL
 */
public final class MqTransactionSupport {

    private MqTransactionSupport() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 在事务提交后执行发送动作，无事务时立即执行
     * <p>
     * 事务回滚时动作不会被执行，消息不会留在队列里产生「未提交数据已被消费」的竞态
     *
     * @param action 实际发送动作
     */
    public static void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                /**
                 * 事务提交后执行发送动作
                 */
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
            return;
        }
        action.run();
    }
}
