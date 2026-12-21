package com.dwl.common.constant.system.gitrepository;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * Git 仓库常量
 * <p>
 * 统一维护仓库分支缓存有效期等固定值。
 *
 * @Author ByDWL
 */
public final class GitRepositoryConstant {

    /**
     * 仓库分支缓存有效期（小时）
     */
    public static final long BRANCH_CACHE_TTL_HOURS = 24L;

    private GitRepositoryConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}