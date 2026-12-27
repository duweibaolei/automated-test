package com.dwl.common.transaction;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.NUMBER_CONFLICT_MAX_ATTEMPTS;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.NUMBER_CONFLICT_RETRY_BACKOFF_MAX_MS;

/**
 * 编号冲突重试器
 * <p>
 * 编号仍是库内最大流水 +1，并发创建或导入时可能撞唯一键；重试必须在编写器事务之外重新进入
 * Handler，避免同一事务快照重复取号。用例创建与测试任务创建共用本组件，冲突耗尽时按调用方
 * 指定的错误码抛出业务异常
 *
 * @Author ByDWL
 */
@Slf4j
@Component
public class NoCollisionRetry {

    /**
     * 编号唯一键冲突时重试，耗尽后返回用例编号已存在
     *
     * @param action 调用 CommandHandler 的动作
     * @param <T>    返回类型
     * @return 动作结果
     */
    public <T> T execute(Supplier<T> action) {
        return execute(action, ErrorCode.CASE_NO_EXISTS, null);
    }

    /**
     * 编号唯一键冲突时重试，耗尽后按指定错误码抛出
     *
     * @param action           调用 CommandHandler 的动作
     * @param exhaustedCode    重试耗尽时的错误码
     * @param exhaustedMessage 重试耗尽时的提示文案，为空时使用错误码默认文案
     * @param <T>              返回类型
     * @return 动作结果
     */
    public <T> T execute(Supplier<T> action, ErrorCode exhaustedCode, String exhaustedMessage) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (DuplicateKeyException exception) {
                if (attempt >= NUMBER_CONFLICT_MAX_ATTEMPTS) {
                    log.error("编号冲突，重试次数已耗尽：attempts={}，errorCode={}",
                            attempt, exhaustedCode.getCode(), exception);
                    throw Objects.isNull(exhaustedMessage)
                            ? new BusinessException(exhaustedCode)
                            : new BusinessException(exhaustedCode, exhaustedMessage);
                }
                log.warn("编号冲突，准备重试：attempt={}", attempt);
                pauseBeforeRetry();
            }
        }
    }

    /**
     * 重试前随机退避，打散并发冲突方的重试节奏
     */
    private void pauseBeforeRetry() {
        long delayMs = ThreadLocalRandom.current().nextLong(1, NUMBER_CONFLICT_RETRY_BACKOFF_MAX_MS + 1L);
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}