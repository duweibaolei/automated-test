package com.dwl.dao.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.agent.aggregate.AgentMemory;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Agent 长期记忆 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "Agent 长期记忆 Mapper 接口")
@Mapper
public interface AgentMemoryMapper extends BaseMapper<AgentMemory> {

    /**
     * 查询语义召回候选。只取已有向量的行，按命中次数与更新时间排序；打分在 AI 服务侧完成
     *
     * @param embeddingModel 向量模型，为空不过滤
     * @param limit          候选数量上限
     * @return 候选记忆
     */
    @Select("""
        <script>
            SELECT ID, MEMORY_TYPE, SOURCE_TYPE, PATTERN_KEY, PATTERN_VALUE, CONFIDENCE, HIT_COUNT,
                CONTENT_CHECKSUM, EMBEDDING_MODEL, DIM, EMBEDDING
            FROM agent_memory
            WHERE IS_DELETE = 0
                AND EMBEDDING IS NOT NULL
                AND DIM &gt; 0
            <if test="embeddingModel != null and embeddingModel != ''">
                AND EMBEDDING_MODEL = #{embeddingModel}
            </if>
            ORDER BY HIT_COUNT DESC,
                UPDATED_AT DESC,
                ID DESC
            LIMIT #{limit}
        </script>
        """)
    List<AgentMemory> selectRecallCandidates(@Param("embeddingModel") String embeddingModel,
                                             @Param("limit") int limit);
}
