package com.dwl.dao.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dwl.dao.agent.infrastructure.dto.AgentSessionSummaryRow;
import com.dwl.model.domain.agent.aggregate.AgentConversation;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * Agent 对话记录 Mapper 接口
 * <p>
 * 除基础 CRUD 外，提供按会话聚合的读侧查询。
 * 自定义 SQL 不会自动注入逻辑删除条件，因此显式限定 is_delete = 0
 *
 * @Author ByDWL
 */
@Schema(description = """
        Agent 对话记录 Mapper 接口
        
        除基础 CRUD 外，提供按会话聚合的读侧查询。
        自定义 SQL 不会自动注入逻辑删除条件，因此显式限定 is_delete = 0。
        """)
@Mapper
public interface AgentConversationMapper extends BaseMapper<AgentConversation> {

    /**
     * 分页查询会话汇总
     *
     * @param page    分页参数
     * @param keyword 会话 ID 关键字，可为空
     * @return 会话汇总分页结果
     */
    @Select({"""
        <script>
            SELECT SESSION_ID, COUNT(DISTINCT RUN_ID) AS RUN_COUNT, COUNT(*) AS MESSAGE_COUNT,
                MAX(CREATED_AT) AS LAST_ACTIVE_AT
            FROM agent_conversation
            WHERE IS_DELETE = 0
            <if test="keyword != null and keyword != ''">
                AND SESSION_ID LIKE CONCAT('%', #{keyword}, '%')
            </if>
            GROUP BY SESSION_ID
            ORDER BY LAST_ACTIVE_AT DESC
        </script>
        """})
    IPage<AgentSessionSummaryRow> selectSessionSummaries(IPage<AgentSessionSummaryRow> page,
                                                         @Param("keyword") String keyword);
}
