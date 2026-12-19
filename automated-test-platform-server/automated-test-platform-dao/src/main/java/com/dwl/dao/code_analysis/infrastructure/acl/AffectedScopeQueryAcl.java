package com.dwl.dao.code_analysis.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.code_analysis.mapper.AffectedScopeMapper;
import com.dwl.model.domain.code_analysis.entity.AffectedScope;
import com.dwl.model.domain.test_management.port.AffectedScopeQueryPort;
import com.dwl.model.domain.test_management.port.AffectedScopeSnapshot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.IMPACT_KIND_CHANGED_SYMBOL;
import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.IMPACT_KIND_SYMBOL;

/**
 * 影响范围查询防腐层
 * <p>
 * 实现测试管理域声明的读取端口，把代码分析域的实体翻译为最小快照；只做读取与过滤，不修改代码分析域数据。
 *
 * @Author ByDWL
 */
@Schema(description = """
        影响范围查询防腐层
        
        实现测试管理域声明的读取端口，把代码分析域的实体翻译为最小快照；只做读取与过滤，不修改代码分析域数据。
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class AffectedScopeQueryAcl implements AffectedScopeQueryPort {

    private final AffectedScopeMapper affectedScopeMapper;

    /**
     * 查询某次分析的影响范围快照
     *
     * @param analysisId 分析 ID
     * @return 影响范围快照，按条目 ID 升序
     */
    @Override
    public List<AffectedScopeSnapshot> findScopeSnapshots(Long analysisId) {
        if (Objects.isNull(analysisId)) {
            return List.of();
        }
        return affectedScopeMapper.selectList(new LambdaQueryWrapper<AffectedScope>()
                        .eq(AffectedScope::getAnalysisId, analysisId)
                        .orderByAsc(AffectedScope::getId))
                .stream()
                .filter(Objects::nonNull)
                .filter(scope -> StringUtils.isNotNull(scope.getScopePath()))
                .filter(scope -> !isSymbolScope(scope))
                .map(scope -> new AffectedScopeSnapshot(
                        scope.getScopeType(), scope.getScopeName(), scope.getScopePath()))
                .toList();
    }

    /**
     * 判断是否为符号级条目
     *
     * @param scope 影响范围
     * @return 符号级条目返回 true
     */
    private boolean isSymbolScope(AffectedScope scope) {
        return IMPACT_KIND_SYMBOL.equals(scope.getImpactKind())
                || IMPACT_KIND_CHANGED_SYMBOL.equals(scope.getImpactKind());
    }
}
