package com.dwl.service.system.application.service.user;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.system.application.handler.user.query.UserDetailQueryHandler;
import com.dwl.service.system.application.handler.user.query.UserPageQueryHandler;
import com.dwl.service.system.application.query.user.UserDetailQuery;
import com.dwl.service.system.application.query.user.UserPageQuery;
import com.dwl.service.system.application.vo.user.UserVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 用户查询应用服务
 * <p>
 * 负责用户分页与详情查询的 QueryHandler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        用户查询应用服务
        
        负责用户分页与详情查询的 QueryHandler 编排，不包含业务规则
        """)
public class UserQueryService implements ApplicationService {

    /** 协作依赖：{@link UserPageQueryHandler} */
    private final UserPageQueryHandler userPageQueryHandler;
    /** 协作依赖：{@link UserDetailQueryHandler} */
    private final UserDetailQueryHandler userDetailQueryHandler;

    /**
     * 分页查询用户
     *
     * @param query 用户分页查询
     * @return 分页用户列表
     */
    public PageResult<UserVO> pageUsers(UserPageQuery query) {
        return userPageQueryHandler.handle(query);
    }

    /**
     * 查询用户详情（含角色）
     *
     * @param query 用户详情查询
     * @return 用户详情 VO
     */
    public UserVO getUserDetail(UserDetailQuery query) {
        return userDetailQueryHandler.handle(query);
    }
}