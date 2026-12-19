package com.dwl.dao.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.dao.knowledge.dto.KnowledgeCandidateRow;
import com.dwl.dao.knowledge.dto.KnowledgeChunkSnippetRow;
import com.dwl.model.domain.knowledge.aggregate.KnowledgeChunk;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Collection;
import java.util.List;

/**
 * 知识切片 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "知识切片 Mapper 接口")
@Mapper
public interface KnowledgeChunkMapper extends BaseMapper<KnowledgeChunk> {

    /**
     * 查询检索候选
     *
     * @param baseId         知识库 ID，为空表示全部启用知识库
     * @param embeddingModel 向量模型，为空不过滤
     * @param limit          候选数量上限
     * @return 候选行
     */
    @Select("""
        <script>
            SELECT c.id AS chunk_id, c.doc_id, c.dim, c.embedding
            FROM knowledge_chunk c
            WHERE c.is_delete = 0
                AND c.embedding IS NOT NULL
            <if test="baseId != null">
                AND c.base_id = #{baseId}
            </if>
            <if test="baseId == null">
                AND EXISTS (
                    SELECT 1
                    FROM knowledge_base b
                    WHERE b.id = c.base_id
                        AND b.is_delete = 0
                        AND b.status = 1
                )
            </if>
            <if test="embeddingModel != null and embeddingModel != ''">
                AND c.embedding_model = #{embeddingModel}
            </if>
            ORDER BY c.updated_at DESC,
                c.id DESC
            LIMIT #{limit}
        </script>
        """)
    List<KnowledgeCandidateRow> selectCandidates(@Param("baseId") Long baseId,
                                                 @Param("embeddingModel") String embeddingModel,
                                                 @Param("limit") int limit);

    /**
     * 按 ID 批量查询命中正文
     *
     * @param chunkIds 切片 ID 集合，不可为空
     * @return 切片正文行
     */
    @Select("""
        <script>
            SELECT c.id AS chunk_id, c.doc_id, c.content, d.title AS document_title
            FROM knowledge_chunk c
            LEFT JOIN knowledge_document d ON d.id = c.doc_id
                AND d.is_delete = 0
            WHERE c.is_delete = 0
                AND c.id IN
                <foreach collection="chunkIds" item="chunkId" open="(" separator="," close=")">
                    #{chunkId}
                </foreach>
        </script>
        """)
    List<KnowledgeChunkSnippetRow> selectSnippetsByIds(@Param("chunkIds") Collection<Long> chunkIds);

    /**
     * 按文档 ID 查询全部切片（含已逻辑删除的行）
     *
     * @param docId 文档 ID
     * @return 切片行
     */
    @Select("SELECT id, doc_id, base_id, chunk_index, is_delete FROM knowledge_chunk WHERE doc_id = #{docId}")
    List<KnowledgeChunk> selectAllByDocIdIncludingDeleted(@Param("docId") Long docId);

    /**
     * 按主键刷新切片内容并复活
     *
     * @param chunk 切片（必须带 ID）
     * @return 影响行数
     */
    @Update("""
        UPDATE knowledge_chunk
        SET content = #{chunk.content},
            content_checksum = #{chunk.contentChecksum},
            embedding_model = #{chunk.embeddingModel},
            dim = #{chunk.dim},
            embedding = #{chunk.embedding},
            is_delete = 0,
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{chunk.id}
        """)
    int refreshById(@Param("chunk") KnowledgeChunk chunk);
}
