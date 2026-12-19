<!--
  用例覆盖范围面板
  职责：展示覆盖范围表格和空状态，不维护范围编辑逻辑

  @Author ByDWL
-->
<script lang="ts" setup>
import {CASE_SCOPE_COLUMNS} from '../config'

const cellRenderers = {
  scopeType: statusCell<CaseScopeRelation>((record) => metaOf(SCOPE_TYPE_META, record.scopeType)),
  scopePathPattern: textCell<CaseScopeRelation>((record) => record.scopePathPattern, 'mono'),
}

defineProps<{
  // 用例覆盖范围
  scopes: CaseScopeRelation[]
}>()
</script>

<template>
  <CaseDetailSection title="覆盖范围">
    <DataTable :cell-renderers="cellRenderers" :columns="CASE_SCOPE_COLUMNS" :data-source="scopes" size="small"/>
    <div v-if="!scopes.length" class="case-scope__empty text-muted">
      暂未声明覆盖范围，变更分析不会自动圈选该用例
    </div>
  </CaseDetailSection>
</template>

<style scoped>
.case-scope__empty {
  margin-top: 8px;
  font-size: 12px;
}
</style>
