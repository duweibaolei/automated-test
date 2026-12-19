<!--
  用例关联绑定区
  职责：统一已绑定标签展示、追加多选、单项移除与清空确认；不调用业务接口

  @Author ByDWL
-->
<script lang="ts" setup>
const props = withDefaults(
    defineProps<{
      // 分区标题
      title: string
      // 当前用例 ID，切换用例时清空待选值
      caseId?: Id
      // 已绑定项
      boundItems: CaseBindingItem[]
      // 全部可绑定选项
      options: SelectOption<Id>[]
      // 多选占位提示
      placeholder: string
      // 无绑定时的提示
      emptyText: string
      // 清空确认文案
      clearTitle: string
      // 标签颜色解析，未传时使用默认颜色
      tagColor?: (item: CaseBindingItem) => string
    }>(),
    {
      tagColor: undefined,
    },
)

const emit = defineEmits<{
  bind: [ids: Id[]]
  unbind: [id: Id]
  clear: []
}>()

const pendingIds = ref<Id[]>([])

// 已绑定项不再出现在追加选项中，保持原过滤规则
const availableOptions = computed(() => {
  const boundIds = new Set(props.boundItems.map((item) => item.id))
  return props.options.filter((option) => !boundIds.has(option.value))
})

watch(
    () => props.caseId,
    () => {
      pendingIds.value = []
    },
)

function submitBind(): void {
  if (!pendingIds.value.length) {
    return
  }
  emit('bind', [...pendingIds.value])
  pendingIds.value = []
}

function colorOf(item: CaseBindingItem): string {
  return props.tagColor?.(item) ?? item.color ?? 'blue'
}
</script>

<template>
  <CaseDetailSection :title="title">
    <template v-if="boundItems.length" #actions>
      <DeleteAction :title="clearTitle" cancel-text="取消" ok-text="清空" @confirm="emit('clear')">
        清空
      </DeleteAction>
    </template>

    <div class="case-binding__list">
      <a-tag
          v-for="item in boundItems"
          :key="item.id"
          :color="colorOf(item)"
          closable
          @close="emit('unbind', item.id)"
      >
        {{ item.label }}
      </a-tag>
      <span v-if="!boundItems.length" class="text-muted">{{ emptyText }}</span>
    </div>

    <div class="case-binding__form">
      <a-select
          v-model:value="pendingIds"
          :options="availableOptions"
          :placeholder="placeholder"
          mode="multiple"
          style="flex: 1"
      />
      <ActionButton
          :disabled="!pendingIds.length"
          :show-icon="false"
          action="default"
          size="small"
          text="绑定"
          type="primary"
          @click="submitBind"
      />
    </div>
  </CaseDetailSection>
</template>

<style scoped>
.case-binding__list {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  font-size: 12px;
}

.case-binding__form {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}
</style>
