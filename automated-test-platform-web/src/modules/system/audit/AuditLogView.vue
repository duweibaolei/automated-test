<!--
  审计日志

  只读展示关键操作的审计记录，登录即可访问，不分页筛选
  @Author ByDWL
-->
<script lang="ts" setup>
const {
  rows: records,
  loading,
  total,
  pageNum,
  pageSize,
  load: loadLogs,
  handlePageChange,
} = usePagedListQuery<AuditLogItem>({
  clearOnError: true,
  // 失败提示由请求层统一弹出，页面只置空列表并展示错误态
  request: (pageNum, pageSize) => getAuditLogs({pageNum, pageSize}),
})

onMounted(() => {
  void loadLogs()
})
</script>

<template>
  <div class="page">
    <PageHeader description="记录登录、用户与角色权限变更、用例、任务与报告等关键操作" title="审计日志"/>

    <SectionCard class="panel">
      <DataTable
          :cell-renderers="AUDIT_CELL_RENDERERS"
          :columns="AUDIT_LOG_TABLE_COLUMNS"
          :data-source="records"
          :loading="loading"
          :scroll="{x: 1120}"
          empty-description="暂无审计日志"
      />

      <TablePagination
          :current="pageNum"
          :page-size="pageSize"
          :show-total="(count: number) => `共 ${count} 条`"
          :total="total"
          show-size-changer
          @change="handlePageChange"
      />
    </SectionCard>
  </div>
</template>

<style scoped>
.page {
  padding: 20px;
}

.panel {
  border-radius: 12px;
}
</style>
