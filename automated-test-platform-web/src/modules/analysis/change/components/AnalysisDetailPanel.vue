<!--
  变更分析详情面板
  职责：编排变更主体描述、AI 摘要、变更规模与评分依据、影响范围区块、关联提交与手动说明，
  圈选调整、人工范围与风险/回归操作由子组件或页面事件承接

  @Author ByDWL
-->
<script lang="ts" setup>
import {COLOR_PRIMARY} from '@/constants/theme'
import {ANALYSIS_DETAIL_DESCRIPTION_FIELDS, formatChangeSize} from '../config'
import AnalysisAiSummaryCard from './detail/AnalysisAiSummaryCard.vue'
import AnalysisChangeFilesCard from './detail/AnalysisChangeFilesCard.vue'
import ImpactScopeSection from './scope/ImpactScopeSection.vue'

const props = defineProps<{
  // 详情数据
  detail: ChangeAnalysisDetail | null
  // 详情加载中
  loading: boolean
  // 详情加载失败
  error: boolean
}>()

// AI / 人工 / 生效三值
const riskTriple = computed(() => riskLevelTriple(props.detail?.analysis ?? {}))

const emit = defineEmits<{
  retry: []
  refresh: []
  'adjust-risk': []
  'create-regression-task': []
}>()

const analysisId = computed(() => props.detail?.analysis.id)

const commitCellRenderers = {
  commitHash: textCell<GitCommit>((record) => formatNullableText(record.commitHash), 'mono', {
    fontWeight: 600,
    color: COLOR_PRIMARY,
  }),
  changeSize: textCell<GitCommit>((record) => formatChangeSize(record)),
  commitTime: textCell<GitCommit>((record) => formatDateTimeOrUnknown(record.commitTime)),
}
</script>

<template>
  <SectionCard class="panel-card">
    <a-spin :spinning="loading">
      <a-empty v-if="error" description="变更分析详情加载失败">
        <ActionButton
            :show-icon="false"
            action="refresh"
            text="重新加载"
            type="primary"
            @click="emit('retry')"
        />
      </a-empty>

      <a-empty v-else-if="!detail" description="请选择左侧分析记录查看详情"/>

      <template v-else>
        <div class="section-title">
          <span>变更详情 — {{ detail.analysis.analysisNo }}</span>
          <div class="detail-tags">
            <StatusTag :meta="metaOf(RISK_LEVEL_META, riskTriple.effective)"/>
            <StatusTag :meta="metaOf(ANALYSIS_STATUS_META, detail.analysis.status)"/>
            <a-tooltip
                :title="
                                detail.analysis.status === ANALYSIS_STATUS.COMPLETED ? '' : '分析完成后才能生成回归任务'
                            "
            >
              <ActionButton
                  :disabled="detail.analysis.status !== ANALYSIS_STATUS.COMPLETED"
                  :show-icon="false"
                  action="default"
                  size="small"
                  text="生成回归任务"
                  @click="emit('create-regression-task')"
              />
            </a-tooltip>
            <ActionButton
                :show-icon="false"
                action="default"
                size="small"
                text="调整风险等级"
                @click="emit('adjust-risk')"
            />
          </div>
        </div>

        <DescriptionList
            :column="1"
            :data="detail.analysis"
            :fields="ANALYSIS_DETAIL_DESCRIPTION_FIELDS"
            bordered
            size="small"
        >
          <template #startCommitHash>
            <span class="mono">{{ formatCommitRange(detail.analysis) }}</span>
          </template>
          <template #triggerSource>
            <StatusTag :meta="metaOf(TRIGGER_SOURCE_META, detail.analysis.triggerSource)"/>
          </template>
          <template #riskLevel>
                        <span class="risk-triple">
                            <StatusTag v-if="riskTriple.ai" :meta="metaOf(RISK_LEVEL_META, riskTriple.ai)"/>
                            <span v-else class="text-muted">AI -</span>
                            <StatusTag v-if="riskTriple.manual" :meta="metaOf(RISK_LEVEL_META, riskTriple.manual)"/>
                            <span v-else class="text-muted">人工 -</span>
                            <StatusTag
                                v-if="riskTriple.effective"
                                :meta="metaOf(RISK_LEVEL_META, riskTriple.effective)"
                            />
                            <span v-else class="text-muted">生效 -</span>
                        </span>
          </template>
        </DescriptionList>

        <AnalysisAiSummaryCard :analysis="detail.analysis"/>

        <AnalysisChangeFilesCard :detail="detail"/>

        <ImpactScopeSection :analysis-id="analysisId" :scopes="detail.scopes" @refresh="emit('refresh')"/>

        <div class="sub-title">关联提交</div>
        <a-empty v-if="detail.commits.length === 0" description="暂无关联提交数据"/>
        <DataTable
            v-else
            :cell-renderers="commitCellRenderers"
            :columns="DETAIL_COMMIT_COLUMNS"
            :data-source="detail.commits"
            size="small"
        />

        <div class="sub-title">手动补充说明</div>
        <p class="manual-description">{{ formatNullableText(detail.analysis.manualDescription) }}</p>
      </template>
    </a-spin>
  </SectionCard>
</template>

<style scoped>
.panel-card {
  min-height: 420px;
  border-radius: 10px;
}

.section-title {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.detail-tags {
  display: flex;
  gap: 6px;
}

.risk-triple {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  font-weight: 600;
}

.manual-description {
  margin: 0;
  font-size: 13px;
  color: rgba(0, 0, 0, 0.65);
}
</style>
