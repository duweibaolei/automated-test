<!--
  定时任务面板
  职责：对接后端定时任务分页接口，提供新增、编辑、启停与删除操作

  @Author ByDWL
-->
<script lang="ts" setup>
import {FIRST_PAGE_NUM} from '@/constants/common'
import {COMPACT_PAGE_SIZE} from '@/constants/pagination'
import {TASK_CASE_SCOPE} from '@/constants/task'
import type {ScheduledFormState} from '../config'
import {
  createScheduledForm,
  createScheduledFormFields,
  SCHEDULED_TABLE_COLUMNS,
  scheduledEnabledMeta,
  toScheduledEditForm,
} from '../config'

const props = defineProps<{
  // 执行环境选项
  envOptions: SelectOption<Id>[]
  // 用例选项
  caseOptions: TaskCaseOption[]
}>()

// 每页条数
const PAGE_SIZE = COMPACT_PAGE_SIZE

// 定时任务行
const rows = ref<TestTask[]>([])
const total = ref(0)
const page = ref(FIRST_PAGE_NUM)
const loading = ref(false)
const errorMessage = ref('')

// 表单状态
const formOpen = ref(false)
const submitting = ref(false)
const form = reactive<ScheduledFormState>(createScheduledForm(props.envOptions))

const caseSelectOptions = computed(() =>
    props.caseOptions.map((item) => ({label: `${item.caseNo} ${item.caseName}`, value: item.id})),
)

const formFields = computed(() =>
    createScheduledFormFields(Boolean(form.taskId), props.envOptions, caseSelectOptions.value),
)

const modalTitle = computed(() => (form.taskId ? '编辑定时任务' : '新增定时任务'))

const cellRenderers = {
  nextFireTime: displayCell<TestTask>((record) => record.nextFireTime, 'datetime', '—'),
  enabled: tagCell<TestTask>(
      (record) => scheduledEnabledMeta(record.enabled).label,
      (record) => scheduledEnabledMeta(record.enabled).color,
  ),
  browserType: textCell<TestTask>((record) => BROWSER_LABEL[record.browserType] ?? record.browserType),
}

// 判断表格行记录是否为任务模型
function isTestTask(value: unknown): value is TestTask {
  if (typeof value !== 'object' || value === null) {
    return false
  }
  const record = value as Record<string, unknown>
  return typeof record.id === 'string' && typeof record.taskNo === 'string' && typeof record.taskName === 'string'
}

// 表格行记录转任务模型，不符合任务字段约定时直接报错
function asTask(record: Record<string, unknown>): TestTask {
  if (!isTestTask(record)) {
    throw new Error('定时任务行数据格式不正确')
  }
  return record
}

// 加载定时任务分页
async function load(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await pageTasks({
      triggerSource: 'scheduled',
      pageNum: page.value,
      pageSize: PAGE_SIZE,
    })
    rows.value = result.data
    total.value = result.total
  } catch {
    rows.value = []
    total.value = 0
    errorMessage.value = '定时任务加载失败'
  } finally {
    loading.value = false
  }
}

// 打开新增弹窗
function openCreate(): void {
  Object.assign(form, createScheduledForm(props.envOptions))
  formOpen.value = true
}

// 打开编辑弹窗
function openEdit(task: TestTask): void {
  Object.assign(form, toScheduledEditForm(task), {caseIds: []})
  formOpen.value = true
}

// 校验表单
function validate(): boolean {
  if (!form.taskName.trim()) {
    message.warning('请填写任务名称')
    return false
  }
  if (!form.cronExpression.trim()) {
    message.warning('请填写 CRON 表达式')
    return false
  }
  if (!form.taskId && form.caseIds.length === 0) {
    message.warning('请至少选择一条用例')
    return false
  }
  return true
}

// 提交表单
async function submit(): Promise<void> {
  if (!validate()) {
    return
  }
  submitting.value = true
  try {
    if (form.taskId) {
      await updateTestTask(form.taskId, {
        taskName: form.taskName,
        envId: form.envId,
        browserType: form.browserType,
        concurrency: form.concurrency,
        retryCount: form.retryCount,
        scheduleCron: form.cronExpression,
      })
      message.success('定时任务已更新')
    } else {
      await createTask({
        taskName: form.taskName,
        caseScope: TASK_CASE_SCOPE.CASE_SET,
        caseIds: form.caseIds,
        envId: form.envId,
        browserType: form.browserType,
        concurrency: form.concurrency,
        retryTimes: form.retryCount,
        scheduled: true,
        cronExpression: form.cronExpression,
      })
      message.success('定时任务已创建')
    }
    formOpen.value = false
    if (page.value !== FIRST_PAGE_NUM) {
      page.value = FIRST_PAGE_NUM
    } else {
      await load()
    }
  } catch {
    // 统一请求层已提示错误
  } finally {
    submitting.value = false
  }
}

// 启用/停用
async function toggleEnabled(task: TestTask): Promise<void> {
  try {
    if (task.enabled === false) {
      await enableTestTask(task.id)
      message.success('定时任务已启用')
    } else {
      await disableTestTask(task.id)
      message.success('定时任务已停用')
    }
    await load()
  } catch {
    // 统一请求层已提示错误
  }
}

// 删除
async function removeTask(task: TestTask): Promise<void> {
  try {
    await deleteTestTask(task.id)
    message.success('定时任务已删除')
    // 当前页删空且不在第一页时页码回退，watch(page) 会触发重新加载
    if (rows.value.length === 1 && page.value > 1) {
      page.value -= 1
    } else {
      await load()
    }
  } catch {
    // 统一请求层已提示错误
  }
}

watch(page, () => {
  void load()
})

onMounted(() => {
  void load()
})
</script>

<template>
  <div>
    <PageToolbar>
      <template #left>
        <span class="text-muted">共 {{ total }} 个定时任务，到点由后端调度中心自动派生执行实例</span>
      </template>
      <template #right>
        <ActionButton action="create" text="新增定时任务" @click="openCreate"/>
      </template>
    </PageToolbar>

    <SectionCard>
      <a-spin :spinning="loading">
        <DataTable
            :cell-renderers="cellRenderers"
            :columns="SCHEDULED_TABLE_COLUMNS"
            :data-source="rows"
            :row-key="(record: TestTask) => record.id"
        >
          <template #bodyCell="{column, record}">
            <template v-if="column.key === 'action'">
              <a-space>
                <ActionButton
                    :show-icon="false"
                    action="edit"
                    size="small"
                    type="link"
                    @click="openEdit(asTask(record))"
                />
                <ActionButton
                    :action="asTask(record).enabled === false ? 'enable' : 'disable'"
                    :show-icon="false"
                    :text="asTask(record).enabled === false ? '启用' : '停用'"
                    size="small"
                    type="link"
                    @click="toggleEnabled(asTask(record))"
                />
                <DeleteAction
                    cancel-text="取消"
                    ok-text="删除"
                    title="确认删除该定时任务？"
                    @confirm="removeTask(asTask(record))"
                />
              </a-space>
            </template>
          </template>
        </DataTable>

        <a-empty v-if="rows.length === 0 && !loading" :description="errorMessage || '暂无定时任务'"/>
      </a-spin>

      <TablePagination
          v-model:current="page"
          :page-size="PAGE_SIZE"
          :show-size-changer="false"
          :total="total"
          spacing="compact"
      />
    </SectionCard>

    <FormModal
        v-model:open="formOpen"
        :submitting="submitting"
        :title="modalTitle"
        :width="620"
        destroy-on-close
        @submit="submit"
    >
      <SchemaForm :fields="formFields" :model="form">
        <template #cronExpression>
          <a-input v-model:value="form.cronExpression" placeholder="0 0 2 * * ?"/>
          <div class="cron-presets">
            <a-tag
                v-for="preset in CRON_PRESETS"
                :key="preset.value"
                class="cron-presets__tag"
                @click="form.cronExpression = preset.value"
            >
              {{ preset.label }}
            </a-tag>
          </div>
        </template>
      </SchemaForm>
    </FormModal>
  </div>
</template>

<style scoped>
.cron-presets {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 8px;
}

.cron-presets__tag {
  cursor: pointer;
}
</style>
