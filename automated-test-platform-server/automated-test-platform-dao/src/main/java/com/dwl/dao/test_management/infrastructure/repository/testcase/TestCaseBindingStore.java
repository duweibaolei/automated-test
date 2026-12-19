package com.dwl.dao.test_management.infrastructure.repository.testcase;

import com.dwl.dao.test_management.mapper.dataset.CaseDataSetRelationMapper;
import com.dwl.dao.test_management.mapper.link.CaseLinkRelationMapper;
import com.dwl.dao.test_management.mapper.tag.CaseTagRelationMapper;
import com.dwl.model.domain.test_management.entity.CaseDataSetRelation;
import com.dwl.model.domain.test_management.entity.CaseLinkRelation;
import com.dwl.model.domain.test_management.entity.CaseTagRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.*;

/**
 * 用例绑定关系存储
 * <p>
 * 负责用例与标签、链路、测试数据集关联关系的追加与解绑；
 * 已逻辑删除的关联通过复活原行避免唯一键冲突
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例绑定关系存储
        
        负责用例与标签、链路、测试数据集关联关系的追加与解绑；已逻辑删除的关联通过复活原行避免唯一键冲突
        """)
@Repository
@RequiredArgsConstructor
public class TestCaseBindingStore {

    private final CaseTagRelationMapper caseTagRelationMapper;
    private final CaseLinkRelationMapper caseLinkRelationMapper;
    private final CaseDataSetRelationMapper caseDataSetRelationMapper;

    /**
     * 追加绑定用例标签
     * <p>
     * 未删除的关联直接跳过（幂等）；已逻辑删除的关联复活原行；其余插入新行
     *
     * @param caseId 用例 ID
     * @param tagIds 标签 ID 列表
     */
    public void addTagRelations(Long caseId, List<Long> tagIds) {
        if (Objects.isNull(tagIds) || tagIds.isEmpty()) {
            return;
        }
        Map<Long, CaseTagRelation> existing = new LinkedHashMap<>();
        for (CaseTagRelation row : caseTagRelationMapper.selectAllByCaseIdIncludingDeleted(caseId)) {
            existing.put(row.getTagId(), row);
        }
        Set<Long> distinctTagIds = new LinkedHashSet<>(tagIds);
        for (Long tagId : distinctTagIds) {
            if (Objects.isNull(tagId)) {
                continue;
            }
            CaseTagRelation row = existing.get(tagId);
            if (Objects.isNull(row)) {
                caseTagRelationMapper.insert(CaseTagRelation.create(caseId, tagId));
            } else if (isDeleted(row.getIsDelete())) {
                caseTagRelationMapper.reviveById(row.getId());
            }
        }
    }

    /**
     * 解绑用例标签
     * <p>
     * tagIds 为 null 或空列表表示清空全部标签绑定；已删除的行跳过
     *
     * @param caseId 用例 ID
     * @param tagIds 待解绑的标签 ID 列表
     */
    public void removeTagRelations(Long caseId, List<Long> tagIds) {
        boolean clearAll = Objects.isNull(tagIds) || tagIds.isEmpty();
        for (CaseTagRelation row : caseTagRelationMapper.selectAllByCaseIdIncludingDeleted(caseId)) {
            if (isDeleted(row.getIsDelete())) {
                continue;
            }
            if (clearAll || tagIds.contains(row.getTagId())) {
                caseTagRelationMapper.logicallyDeleteById(row.getId());
            }
        }
    }

    /**
     * 追加绑定用例链路
     * <p>
     * 未删除的关联直接跳过（幂等）；已逻辑删除的关联复活原行；其余插入新行
     *
     * @param caseId  用例 ID
     * @param linkIds 链路 ID 列表
     */
    public void addLinkRelations(Long caseId, List<Long> linkIds) {
        if (Objects.isNull(linkIds) || linkIds.isEmpty()) {
            return;
        }
        Map<Long, CaseLinkRelation> existing = new LinkedHashMap<>();
        for (CaseLinkRelation row : caseLinkRelationMapper.selectAllByCaseIdIncludingDeleted(caseId)) {
            existing.put(row.getLinkId(), row);
        }
        Set<Long> distinctLinkIds = new LinkedHashSet<>(linkIds);
        for (Long linkId : distinctLinkIds) {
            if (Objects.isNull(linkId)) {
                continue;
            }
            CaseLinkRelation row = existing.get(linkId);
            if (Objects.isNull(row)) {
                caseLinkRelationMapper.insert(CaseLinkRelation.create(caseId, linkId));
            } else if (isDeleted(row.getIsDelete())) {
                caseLinkRelationMapper.reviveById(row.getId());
            }
        }
    }

    /**
     * 解绑用例链路
     * <p>
     * linkIds 为 null 或空列表表示清空全部链路绑定；已删除的行跳过
     *
     * @param caseId  用例 ID
     * @param linkIds 待解绑的链路 ID 列表
     */
    public void removeLinkRelations(Long caseId, List<Long> linkIds) {
        boolean clearAll = Objects.isNull(linkIds) || linkIds.isEmpty();
        for (CaseLinkRelation row : caseLinkRelationMapper.selectAllByCaseIdIncludingDeleted(caseId)) {
            if (isDeleted(row.getIsDelete())) {
                continue;
            }
            if (clearAll || linkIds.contains(row.getLinkId())) {
                caseLinkRelationMapper.logicallyDeleteById(row.getId());
            }
        }
    }

    /**
     * 追加绑定用例测试数据集
     * <p>
     * 未删除的关联直接跳过（幂等）；已逻辑删除的关联复活原行；其余插入新行
     *
     * @param caseId     用例 ID
     * @param dataSetIds 数据集 ID 列表
     */
    public void addDataSetRelations(Long caseId, List<Long> dataSetIds) {
        if (Objects.isNull(dataSetIds) || dataSetIds.isEmpty()) {
            return;
        }
        Map<Long, CaseDataSetRelation> existing = new LinkedHashMap<>();
        for (CaseDataSetRelation row : caseDataSetRelationMapper.selectAllByCaseIdIncludingDeleted(caseId)) {
            existing.put(row.getDataSetId(), row);
        }
        Set<Long> distinctDataSetIds = new LinkedHashSet<>(dataSetIds);
        for (Long dataSetId : distinctDataSetIds) {
            if (Objects.isNull(dataSetId)) {
                continue;
            }
            CaseDataSetRelation row = existing.get(dataSetId);
            if (Objects.isNull(row)) {
                caseDataSetRelationMapper.insert(CaseDataSetRelation.create(caseId, dataSetId));
            } else if (isDeleted(row.getIsDelete())) {
                caseDataSetRelationMapper.reviveById(row.getId());
            }
        }
    }

    /**
     * 解绑用例测试数据集
     * <p>
     * dataSetIds 为 null 或空列表表示清空全部数据集绑定；已删除的行跳过
     *
     * @param caseId     用例 ID
     * @param dataSetIds 待解绑的数据集 ID 列表
     */
    public void removeDataSetRelations(Long caseId, List<Long> dataSetIds) {
        boolean clearAll = Objects.isNull(dataSetIds) || dataSetIds.isEmpty();
        for (CaseDataSetRelation row : caseDataSetRelationMapper.selectAllByCaseIdIncludingDeleted(caseId)) {
            if (isDeleted(row.getIsDelete())) {
                continue;
            }
            if (clearAll || dataSetIds.contains(row.getDataSetId())) {
                caseDataSetRelationMapper.logicallyDeleteById(row.getId());
            }
        }
    }

    /**
     * 判断逻辑删除标识是否已删除
     *
     * @param isDelete 逻辑删除标识
     * @return 已删除返回 true
     */
    private boolean isDeleted(Integer isDelete) {
        return Objects.nonNull(isDelete) && isDelete != 0;
    }
}
