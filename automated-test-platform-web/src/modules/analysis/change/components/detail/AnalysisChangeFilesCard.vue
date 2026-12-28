<!--
  变更详情完整性卡片
  职责：展示变更规模、风险评分与评分依据、变更文件列表及差异补丁截断提示，
  承接详情接口补齐的完整性字段；影响范围数量上限的引擎侧截断标记待契约落地后在此提示

  @Author ByDWL
-->
<script lang="ts" setup>
import {ref} from 'vue'
import {formatFactorScore, formatNullableText, formatScore, formatSizeParts} from '@/modules/analysis/shared/config'
import type {ChangeAnalysisDetail, RiskFactor} from '@/modules/analysis/shared/types'

defineProps<{
    // 当前变更分析详情
    detail: ChangeAnalysisDetail
}>()

// 变更文件默认展示条数，超出后折叠
const DEFAULT_VISIBLE_FILES = 10

// 是否展开全部变更文件
const expanded = ref(false)

function visibleFiles(paths: string[]): string[] {
    return expanded.value ? paths : paths.slice(0, DEFAULT_VISIBLE_FILES)
}

function factorKey(factor: RiskFactor, index: number): string {
    return factor.code ?? factor.name ?? `factor-${index}`
}
</script>

<template>
    <SectionCard class="completeness-card" size="small">
        <div class="completeness-card__title">变更规模与评分依据</div>
        <p><strong>变更规模：</strong>{{ formatSizeParts(detail.additions, detail.deletions, detail.changedFiles) }}</p>
        <p>
            <strong>风险评分：</strong>{{ formatScore(detail.riskScore) }}
            <span class="text-muted">（按下列因素累加，历史数据可能缺少评分）</span>
        </p>
        <div class="factor-list">
            <span v-if="detail.riskFactors == null" class="text-muted">评分依据未知</span>
            <span v-else-if="detail.riskFactors.length === 0" class="text-muted">暂无评分依据</span>
            <span v-for="(factor, index) in detail.riskFactors" :key="factorKey(factor, index)" class="factor-item">
                {{ formatNullableText(factor.name) }}
                <span class="mono factor-code">{{ formatNullableText(factor.code) }}</span>
                <span class="factor-score">{{ formatFactorScore(factor.score) }}</span>
                <span v-if="factor.description" class="text-muted">{{ factor.description }}</span>
            </span>
        </div>

        <a-alert
            v-if="detail.diffTruncated"
            class="truncated-alert"
            message="差异补丁超出保存上限已被截断，当前仅保留部分补丁内容"
            show-icon
            type="warning"
        />

        <div class="sub-title">
            变更文件
            <span class="text-muted">（{{ detail.changedFilePaths?.length ?? 0 }}）</span>
        </div>
        <div v-if="!detail.changedFilePaths || detail.changedFilePaths.length === 0" class="text-muted">
            暂无变更文件记录
        </div>
        <ul v-else class="file-list">
            <li v-for="path in visibleFiles(detail.changedFilePaths)" :key="path" class="mono file-item">
                {{ path }}
            </li>
        </ul>
        <a-button
            v-if="(detail.changedFilePaths?.length ?? 0) > DEFAULT_VISIBLE_FILES"
            size="small"
            type="link"
            @click="expanded = !expanded"
        >
            {{ expanded ? '收起' : `展开全部 ${detail.changedFilePaths?.length} 个文件` }}
        </a-button>
    </SectionCard>
</template>

<style scoped>
.completeness-card {
    margin-top: 16px;
}

.completeness-card__title {
    margin-bottom: 8px;
    font-size: 13px;
    font-weight: 600;
}

.completeness-card p {
    margin: 0 0 6px;
    font-size: 12px;
}

.factor-list {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-bottom: 8px;
}

.factor-item {
    display: inline-flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
    padding: 4px 8px;
    font-size: 12px;
    background: #f8fafc;
    border-radius: 6px;
}

.factor-code {
    color: rgba(0, 0, 0, 0.45);
}

.factor-score {
    font-weight: 600;
    color: #0f172a;
}

.truncated-alert {
    margin-bottom: 8px;
}

.sub-title {
    margin: 10px 0 6px;
    font-size: 13px;
    font-weight: 600;
}

.file-list {
    max-height: 220px;
    margin: 0;
    padding-left: 18px;
    overflow-y: auto;
}

.file-item {
    font-size: 12px;
    line-height: 22px;
    word-break: break-all;
}
</style>
