<!--
  质量报告中心页头
  编排报告发布、缺陷录入与导出菜单，仅向页面转发用户意图，不持有业务状态

  @Author ByDWL
-->
<script lang="ts" setup>
import {REPORT_STATUS} from '@/constants/status'
import type {MenuProps} from 'ant-design-vue'
import {EXPORT_MENU} from '../shared/config'
import type {TestReport} from '../shared/report-types'

defineProps<{
  // 当前报告，用于判定草稿态是否展示发布按钮
  report: TestReport | null
  // 报告写操作进行中
  actionLoading: boolean
  // 导出进行中
  exportLoading: boolean
}>()

const emit = defineEmits<{
  // 发布当前草稿报告
  publish: []
  // 打开缺陷录入弹窗
  createDefect: []
  // 导出菜单点击，仅回传菜单 key
  exportClick: [key: string | number]
}>()

const onMenuClick: MenuProps['onClick'] = ({key}) => {
  emit('exportClick', key)
}
</script>

<template>
  <PageHeader description="测试报告、链路分析、变更质量与质量趋势" title="质量报告中心">
    <template #extra>
      <ActionButton
          v-if="report && report.status === REPORT_STATUS.DRAFT"
          :loading="actionLoading"
          :show-icon="false"
          action="default"
          text="发布报告"
          type="primary"
          @click="emit('publish')"
      />
      <ActionButton action="create" text="录入缺陷" type="default" @click="emit('createDefect')">
        <template #icon>
          <BugOutlined/>
        </template>
      </ActionButton>
      <a-dropdown>
        <ActionButton :loading="exportLoading" action="export" text="导出报告"/>
        <template #overlay>
          <a-menu :items="EXPORT_MENU" @click="onMenuClick"/>
        </template>
      </a-dropdown>
    </template>
  </PageHeader>
</template>
