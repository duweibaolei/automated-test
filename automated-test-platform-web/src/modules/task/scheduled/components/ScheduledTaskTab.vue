<!--
  定时任务面板
  职责：对接后端定时任务分页接口，提供新增、编辑、启停与删除操作

  @Author ByDWL
-->
<script lang="ts" setup>
import {SCHEDULED_TABLE_COLUMNS} from '../config'
import {useScheduledTasks} from '../composables/useScheduledTasks'

const props = defineProps<{
  // 执行环境选项
  envOptions: SelectOption<Id>[]
  // 用例选项
  caseOptions: TaskCaseOption[]
}>()

const {
  PAGE_SIZE,
  rows,
  total,
  page,
  loading,
  errorMessage,
  formOpen,
  submitting,
  form,
  formFields,
  modalTitle,
  cellRenderers,
  asTask,
  openCreate,
  openEdit,
  submit,
  toggleEnabled,
  removeTask,
} = useScheduledTasks(toRef(props, 'envOptions'), toRef(props, 'caseOptions'))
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
