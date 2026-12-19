package com.dwl.dao.quality.infrastructure.acl.source;

import com.dwl.model.domain.execution.aggregate.TestTask;

import java.util.*;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 执行次数与重试口径支持
 * <p>
 * 报告读取、进度聚合与失败重跑共用同一重跑口径：任务的执行次数为空时按首次执行处理，
 * 同一用例的多条重试记录只取重试序号最大的一条作为最终结果，
 * 避免各链路各自实现导致统计口径不一致
 *
 * @Author ByDWL
 */
public final class ExecutionAttemptSupport {

    private ExecutionAttemptSupport() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 解析任务的当前执行次数
     *
     * @param task 任务
     * @return 执行次数，空值按首次执行处理
     */
    public static int attemptOf(TestTask task) {
        return attemptOf(task.getAttemptNo());
    }

    /**
     * 解析执行次数
     *
     * @param attemptNo 执行次数
     * @return 执行次数，空值按首次执行处理
     */
    public static int attemptOf(Integer attemptNo) {
        return Objects.isNull(attemptNo) ? 1 : attemptNo;
    }

    /**
     * 每个用例只保留重试序号最大的执行记录
     * <p>
     * 失败重试会为同一用例新增重试序号更大的记录，统计与展示只取最终一条；
     * 用例键为空时由键函数决定回退方式，并列序号时保留后出现的记录
     *
     * @param executions   执行记录集合
     * @param caseKeyFn    用例键函数
     * @param retryIndexFn 重试序号函数
     * @param <T>          执行记录类型
     * @return 按用例去重后的执行记录，保持首次出现顺序
     */
    public static <T> List<T> latestPerCase(Collection<T> executions,
                                            Function<T, Long> caseKeyFn,
                                            ToIntFunction<T> retryIndexFn) {
        Map<Long, T> latest = new LinkedHashMap<>();
        for (T execution : executions) {
            Long caseKey = caseKeyFn.apply(execution);
            latest.merge(caseKey, execution, (current, candidate) ->
                    retryIndexFn.applyAsInt(candidate) >= retryIndexFn.applyAsInt(current)
                            ? candidate : current);
        }
        return new ArrayList<>(latest.values());
    }

    /**
     * 读取重试序号
     *
     * @param retryIndex 重试序号
     * @return 重试序号，为空时按首次执行处理
     */
    public static int retryIndexOf(Integer retryIndex) {
        return Objects.isNull(retryIndex) ? 0 : retryIndex;
    }
}
