package com.dwl.service.system.application.handler.user.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.system.mapper.user.UserMapper;
import com.dwl.model.domain.system.aggregate.User;
import com.dwl.service.system.application.query.user.UserPageQuery;
import com.dwl.service.system.application.vo.user.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 用户分页查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化（缓存、宽表、ES），不影响写侧
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserPageQueryHandler {

    /** 协作依赖：{@link UserMapper} */
    private final UserMapper userMapper;

    /**
     * 处理用户分页查询
     *
     * @param query 用户分页查询
     * @return 分页用户列表
     */
    public PageResult<UserVO> handle(UserPageQuery query) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .like(StringUtils.isNotNull(query.getUsername()), User::getUsername, query.getUsername())
                .eq(Objects.nonNull(query.getStatus()), User::getStatus, query.getStatus())
                .orderByDesc(User::getCreatedAt);

        return PageQueryExecutor.execute(userMapper, query, wrapper, UserVO::from);
    }
}
