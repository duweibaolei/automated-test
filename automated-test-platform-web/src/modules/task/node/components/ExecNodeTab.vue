<!--
  执行节点面板
  职责：渲染节点筛选、节点概览、节点卡片列表与弹性伸缩配置

  @Author ByDWL
-->
<script lang="ts" setup>
import type {NodeFilterState} from '../config'
import {buildNodeOverviewCards, execNodeStatusMeta, NODE_FILTER_FIELDS, nodeLoadPercent} from '../config'
import type {ExecNodeFilter} from '../../shared/types'

const props = defineProps<{
  // 节点列表
  nodes: ExecNode[]
  // 状态筛选
  filter: ExecNodeFilter
  // 节点概览
  overview: ExecNodeOverview
  // 弹性伸缩配置
  scalingConfig: ExecScalingConfig
  // 加载中
  loading?: boolean
}>()

const emit = defineEmits<{
  'update:filter': [value: ExecNodeFilter]
  'check-all': []
  create: []
  'check-node': [node: ExecNode]
  'enable-node': [node: ExecNode]
  'disable-node': [node: ExecNode]
  'save-scaling-config': [payload: { minInstances: number; maxInstances: number }]
  'edit-node': [node: ExecNode]
  'remove-node': [node: ExecNode]
}>()

const cards = computed(() => buildNodeOverviewCards(props.overview))

const filter = computed<ExecNodeFilter>({
  get: () => props.filter,
  set: (value) => emit('update:filter', value),
})

// FilterBar 接收对象模型；字段写入仍同步到原有 filter 计算属性与 update:filter 事件
const filterModel = reactive<NodeFilterState>({
  get filter() {
    return filter.value
  },
  set filter(value: ExecNodeFilter) {
    filter.value = value
  },
})

// 实例配置弹窗保留原生表单与校验
const scalingOpen = ref(false)
const scalingForm = reactive({
  minInstances: props.scalingConfig.minInstances,
  maxInstances: props.scalingConfig.maxInstances,
})
const scalingFields: FieldSchema<typeof scalingForm>[] = [
  {
    name: 'minInstances',
    label: '最小实例数',
    type: 'number',
    props: {min: 0, max: 100, style: {width: '100%'}},
  },
  {
    name: 'maxInstances',
    label: '最大实例数',
    type: 'number',
    props: {min: 0, max: 100, style: {width: '100%'}},
  },
]

// 打开实例配置并回填当前值
function openScaling(): void {
  scalingForm.minInstances = props.scalingConfig.minInstances
  scalingForm.maxInstances = props.scalingConfig.maxInstances
  scalingOpen.value = true
}

// 校验并提交实例数
function submitScaling(): void {
  const min = Number(scalingForm.minInstances)
  const max = Number(scalingForm.maxInstances)
  if (!Number.isFinite(min) || !Number.isFinite(max) || min < 0 || max > 100 || min > max) {
    message.warning('实例数需满足 0 <= 最小 <= 最大 <= 100')
    return
  }
  emit('save-scaling-config', {minInstances: min, maxInstances: max})
  scalingOpen.value = false
}
</script>

<template>
  <div>
    <FilterBar :fields="NODE_FILTER_FIELDS" :model="filterModel" :show-reset="false" :show-search="false">
      <template #right>
        <ActionButton
            :show-icon="false"
            :text="`实例配置：${scalingConfig.minInstances} ~ ${scalingConfig.maxInstances}`"
            action="default"
            @click="openScaling"
        />
        <ActionButton action="default" text="批量心跳检测" @click="emit('check-all')">
          <template #icon>
            <SyncOutlined/>
          </template>
        </ActionButton>
        <ActionButton action="create" text="新增执行节点" @click="emit('create')"/>
      </template>
    </FilterBar>

    <StatGrid :cards="cards"/>

    <div class="card-list">
      <a-spin :spinning="loading">
        <SectionCard v-for="node in nodes" :key="node.id" class="node-card">
          <div class="node-head">
            <div class="node-title">
              <span class="node-name">{{ node.nodeName }}</span>
              <StatusTag :meta="execNodeStatusMeta(node.status)"/>
            </div>
            <span class="mono text-muted">#{{ node.id }}</span>
          </div>

          <div class="node-meta">
            <span>🌐 {{ node.nodeHost }}:{{ node.nodePort }}</span>
            <span>🖥️ {{ node.browsers.join(' / ') }}</span>
            <span>
                            负载: {{ nodeLoadPercent(node.inFlight, node.maxConcurrency) }}% ({{ node.inFlight ?? 0 }} /
                            {{ node.maxConcurrency }})
                        </span>
            <span>
                            💓 最近心跳:
                            <DisplayValue :value="formatRelative(node.lastHeartbeat)"/>
                        </span>
          </div>

          <a-progress
              :percent="nodeLoadPercent(node.inFlight, node.maxConcurrency)"
              :show-info="false"
              :status="execNodeBadgeStatus(node.status)"
              size="small"
          />

          <div class="node-actions">
            <ActionButton action="default" size="small" text="检测心跳" @click="emit('check-node', node)">
              <template #icon>
                <ThunderboltOutlined/>
              </template>
            </ActionButton>
            <a-popconfirm
                v-if="node.status !== NODE_STATUS.DISABLED"
                cancel-text="取消"
                ok-text="停用"
                title="停用后该节点不再参与任务派发，确认停用？"
                @confirm="emit('disable-node', node)"
            >
              <ActionButton :show-icon="false" action="default" danger size="small" text="停用"/>
            </a-popconfirm>
            <ActionButton
                v-else
                :show-icon="false"
                action="enable"
                ghost
                size="small"
                text="启用"
                type="primary"
                @click="emit('enable-node', node)"
            />
            <ActionButton action="edit" size="small" @click="emit('edit-node', node)"/>
            <DeleteAction
                cancel-text="取消"
                ok-text="删除"
                show-icon
                title="删除后该节点不再出现在节点列表，确认删除？"
                @confirm="emit('remove-node', node)"
            />
          </div>
        </SectionCard>

        <a-empty v-if="nodes.length === 0 && !loading" description="暂无执行节点"/>
      </a-spin>
    </div>

    <a-modal v-model:open="scalingOpen" title="实例数配置" @ok="submitScaling">
      <p class="text-muted">
        仅保存最小/最大实例数口径, 不会自动拉起或销毁节点进程; 多实例需以不同节点名称注册。
      </p>
      <SchemaForm :fields="scalingFields" :model="scalingForm"/>
    </a-modal>
  </div>
</template>

<style scoped>
.node-card {
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.06);
}

.node-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.node-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.node-name {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}

.node-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  margin: 10px 0 12px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.55);
}

.node-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
