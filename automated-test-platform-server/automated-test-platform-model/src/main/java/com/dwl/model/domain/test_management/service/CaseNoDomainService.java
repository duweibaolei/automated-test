package com.dwl.model.domain.test_management.service;

import java.util.Objects;

import static com.dwl.common.constant.common.BizNoConstant.SEQUENCE_FORMAT;
import static com.dwl.common.constant.testmanagement.TestManagementConstant.CASE_NO_PREFIX;

/**
 * 用例编号领域服务
 * <p>
 * 负责用例编号的流水号递增与格式拼装，仓储只提供当前最大流水号查询，
 * 避免编号规则散落在基础设施层实现中。
 *
 * @Author ByDWL
 */
public final class CaseNoDomainService {

    private CaseNoDomainService() {
    }

    /**
     * 生成下一个用例编号
     *
     * @param maxNumber 当前最大用例流水号，无记录时为 null
     * @return 形如 TC-0001 的用例编号
     */
    public static String nextCaseNo(Long maxNumber) {
        long nextNumber = (Objects.isNull(maxNumber) ? 0L : maxNumber) + 1L;
        return CASE_NO_PREFIX + String.format(SEQUENCE_FORMAT, nextNumber);
    }
}
