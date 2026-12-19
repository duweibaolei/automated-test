<!--
  用例版本历史抽屉

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 用例编号，用于标题
  caseNo?: string
  // 版本列表
  versions: CaseVersion[]
  // 加载中
  loading?: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  // 回滚到指定历史版本
  rollback: [version: CaseVersion]
}>()

const visible = computed<boolean>({
  get: () => props.open,
  set: (value) => emit('update:open', value),
})

const title = computed(() => (props.caseNo ? `版本历史 — ${props.caseNo}` : '版本历史'))

// 修改人展示
function modifierText(version: CaseVersion): string {
  return version.modifiedBy ? `修改人 #${version.modifiedBy}` : '修改人 -'
}
</script>

<template>
  <a-drawer v-model:open="visible" :title="title" :width="460">
    <a-spin :spinning="loading">
      <a-empty v-if="!versions.length" description="暂无版本快照"/>
      <a-timeline v-else>
        <a-timeline-item
            v-for="version in versions"
            :key="version.id"
            :color="version.isCurrent ? 'blue' : 'gray'"
        >
          <div class="version-head">
            <strong>v{{ version.version }}</strong>
            <a-tag v-if="version.isCurrent" color="blue">当前版本</a-tag>
            <a-popconfirm
                v-else
                cancel-text="取消"
                ok-text="回滚"
                title="回滚到该版本？当前内容会作为新版本保留，不会丢失历史。"
                @confirm="emit('rollback', version)"
            >
              <ActionButton
                  :show-icon="false"
                  action="default"
                  size="small"
                  text="回滚到此版本"
                  type="link"
              />
            </a-popconfirm>
          </div>
          <div class="version-meta">变更：{{ version.changeSummary }}</div>
          <div class="version-meta">
            {{ modifierText(version) }} ·
            <DisplayValue :value="version.createdAt"/>
          </div>
        </a-timeline-item>
      </a-timeline>
    </a-spin>
  </a-drawer>
</template>

<style scoped>
.version-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.version-meta {
  margin-top: 4px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.5);
}
</style>
