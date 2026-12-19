<!--
  外部用例导入弹窗
  流程：选择 CSV/JSON 文件 -> 校验预览 -> 确认导入 -> 查看结果摘要

  @Author ByDWL
-->

<script lang="ts" setup>
import {CASE_IMPORT_FORMAT, CASE_IMPORT_MAX_ROWS} from '@/constants/testcase'

const cellRenderers = {
  status: tagCell<TestCaseImportRow>(
      (record) => importRowStatusMeta(record.status).label,
      (record) => importRowStatusMeta(record.status).color,
  ),
  errors: textCell<TestCaseImportRow>((record) => formatImportErrors(record.errors)),
}

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{
  'update:open': [value: boolean]
  imported: []
}>()

const form = reactive<ImportCaseFormState>(createImportCaseForm())
const format = computed<CaseImportFormat>({
  get: () => form.format,
  set: (value) => {
    form.format = value
  },
})
const file = computed<File | null>({
  get: () => form.file,
  set: (value) => {
    form.file = value
  },
})
const previewResult = ref<TestCaseImportResult | null>(null)
const importResult = ref<TestCaseImportResult | null>(null)
const previewLoading = ref(false)
const importLoading = ref(false)
const templateLoading = ref(false)

const currentResult = computed(() => importResult.value ?? previewResult.value)

function reset(): void {
  Object.assign(form, createImportCaseForm())
  previewResult.value = null
  importResult.value = null
  previewLoading.value = false
  importLoading.value = false
  templateLoading.value = false
}

function close(): void {
  emit('update:open', false)
}

watch(
    () => props.open,
    (open) => {
      if (open) reset()
    },
)

// 仅取文件，不上传
function handleBeforeUpload(selected: File): boolean {
  const lowerName = selected.name.toLowerCase()
  if (!lowerName.endsWith(`.${CASE_IMPORT_FORMAT.CSV}`) && !lowerName.endsWith(`.${CASE_IMPORT_FORMAT.JSON}`)) {
    message.warning('仅支持 CSV 或 JSON 文件')
    return false
  }
  file.value = selected
  format.value = lowerName.endsWith(`.${CASE_IMPORT_FORMAT.JSON}`) ? CASE_IMPORT_FORMAT.JSON : CASE_IMPORT_FORMAT.CSV
  previewResult.value = null
  importResult.value = null
  return false
}

function handleFormatChange(): void {
  previewResult.value = null
  importResult.value = null
}

function buildFormData(): FormData | null {
  if (!file.value) {
    message.warning('请先选择导入文件')
    return null
  }
  const formData = new FormData()
  formData.append('file', file.value)
  formData.append('format', format.value)
  return formData
}

async function preview(): Promise<void> {
  const formData = buildFormData()
  if (!formData) return
  previewLoading.value = true
  importResult.value = null
  try {
    previewResult.value = await previewImportCases(formData)
  } catch {
    // 失败提示由请求层统一弹出，页面不再重复提示
  } finally {
    previewLoading.value = false
  }
}

async function confirm(): Promise<void> {
  const formData = buildFormData()
  if (!formData) return
  importLoading.value = true
  try {
    importResult.value = await importCases(formData)
    previewResult.value = null
    message.success(
        `导入完成：成功 ${importResult.value.validCount} 条，同名 ${importResult.value.duplicateCount} 条，失败 ${importResult.value.invalidCount} 条`,
    )
    emit('imported')
  } catch {
    // 失败提示由请求层统一弹出，页面不再重复提示
  } finally {
    importLoading.value = false
  }
}

async function downloadTemplate(): Promise<void> {
  templateLoading.value = true
  try {
    const blob = await downloadTestCaseImportTemplate(format.value)
    downloadBlob(blob, `case-import-template.${format.value}`)
  } catch {
    // 下载失败提示由请求层统一弹出，页面不再重复提示
  } finally {
    templateLoading.value = false
  }
}
</script>

<template>
  <a-modal :mask-closable="false" :open="props.open" title="导入测试用例" width="900px" @cancel="close">
    <SchemaForm :fields="IMPORT_CASE_FORM_FIELDS" :model="form" @change="handleFormatChange">
      <template #templateAction>
        <ActionButton
            :loading="templateLoading"
            :text="`下载 ${format.toUpperCase()} 模板`"
            action="export"
            type="link"
            @click="downloadTemplate"
        />
      </template>
      <template #file>
        <a-upload
            :before-upload="handleBeforeUpload"
            :max-count="1"
            :show-upload-list="false"
            accept=".csv,.json"
        >
          <ActionButton action="import" text="选择文件"/>
        </a-upload>
        <span v-if="file" class="file-name">{{ file.name }}</span>
        <span v-else class="text-muted"
        >支持 CSV（UTF-8，表头固定）或 JSON 数组，单次最多 {{ CASE_IMPORT_MAX_ROWS }} 行</span
        >
      </template>
    </SchemaForm>

    <a-alert
        v-if="currentResult"
        :message="`总数 ${currentResult.totalCount} · 有效 ${currentResult.validCount} · 同名 ${currentResult.duplicateCount} · 无效 ${currentResult.invalidCount}`"
        class="summary"
        show-icon
        type="info"
    />

    <DataTable
        v-if="currentResult"
        :cell-renderers="cellRenderers"
        :columns="IMPORT_ROW_COLUMNS"
        :data-source="currentResult.rows"
        :row-key="(row: TestCaseImportRow) => row.rowNo"
        :scroll="{y: 320}"
        size="small"
    />

    <template #footer>
      <ActionButton
          :disabled="previewLoading || importLoading"
          :show-icon="false"
          action="default"
          text="关闭"
          @click="close"
      />
      <ActionButton
          :disabled="!file"
          :loading="previewLoading"
          :show-icon="false"
          action="default"
          text="校验预览"
          @click="preview"
      />
      <ActionButton
          :disabled="!previewResult || previewResult.validCount === 0"
          :loading="importLoading"
          :show-icon="false"
          action="default"
          text="确认导入"
          type="primary"
          @click="confirm"
      />
    </template>
  </a-modal>
</template>

<style scoped>
.file-name {
  margin-left: 12px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.65);
}

.summary {
  margin-bottom: 12px;
}

.text-muted {
  margin-left: 12px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}
</style>
