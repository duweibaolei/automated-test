<!--
  Schema 筛选栏
  职责：组合筛选字段、查询/重置/刷新动作和右侧业务操作，不负责请求与分页

  @Author ByDWL
-->

<script generic="Model extends object = object" lang="ts" setup>
const props = withDefaults(
    defineProps<{
      // 筛选模型，字段更新直接写入该对象
      model: Model
      // 筛选字段
      fields: FieldSchema<Model>[]
      // 是否显示查询按钮
      showSearch?: boolean
      // 是否显示重置按钮
      showReset?: boolean
      // 是否显示刷新按钮
      showRefresh?: boolean
      // 查询加载状态
      loading?: boolean
      // 查询按钮文案，不传时使用 ActionButton 默认“搜索”
      searchText?: string
      // 是否显示查询按钮图标，默认显示
      showSearchIcon?: boolean
      // 是否显示重置按钮图标，默认显示
      showResetIcon?: boolean
      // 查询按钮类型，未传时沿用 ActionButton 的默认样式
      searchType?: 'primary' | 'default' | 'link' | 'text' | 'dashed'
      // 紧凑模式：去掉自身底部间距，适用于卡片右上角等内嵌区域
      compact?: boolean
    }>(),
    {
      showSearch: true,
      showReset: true,
      showRefresh: false,
      loading: false,
      searchText: undefined,
      showSearchIcon: true,
      showResetIcon: true,
      searchType: undefined,
      compact: false,
    },
)

const slots = useSlots()

const emit = defineEmits<{
  search: []
  reset: []
  refresh: []
  change: [name: Extract<keyof Model, string>, value: unknown, model: Model]
}>()

// 只转发实际存在的字段插槽；空插槽会让 SchemaField 误判为自定义控件
const fieldSlotNames = computed(() => props.fields.map((field) => field.name).filter((name) => slots[name]))

function handleFieldChange(name: Extract<keyof Model, string>, value: unknown, model: Model): void {
  emit('change', name, value, model)
}

// 搜索字段与查询按钮共用 search 事件，具体请求和分页仍由页面编排
function handleFieldSearch(): void {
  emit('search')
}

// a-input-search 已自行发出 search，阻止回车继续触发原生表单提交，避免重复查询
function handleEnterKeydown(event: KeyboardEvent): void {
  const target = event.target
  if (target instanceof HTMLInputElement && target.closest('.ant-input-search')) {
    event.preventDefault()
  }
}
</script>

<template>
  <div :class="{'filter-bar--compact': compact}" class="filter-bar" @keydown.enter="handleEnterKeydown">
    <div class="filter-bar__left">
      <slot name="prepend"/>
      <SchemaForm
          :fields="fields"
          :model="model"
          class="filter-bar__form"
          layout="inline"
          @change="handleFieldChange"
          @finish="emit('search')"
          @search="handleFieldSearch"
      >
        <template v-for="name in fieldSlotNames" :key="name" #[name]="slotData">
          <slot :name="name" v-bind="slotData ?? {}"/>
        </template>
        <template v-if="$slots.actions || showSearch || showReset || showRefresh" #actions>
          <slot name="actions">
            <ActionButton
                v-if="showSearch"
                :loading="loading"
                :show-icon="showSearchIcon"
                :text="searchText"
                :type="searchType"
                action="search"
                html-type="submit"
            />
            <ActionButton
                v-if="showReset"
                :show-icon="showResetIcon"
                action="reset"
                @click="emit('reset')"
            />
            <ActionButton v-if="showRefresh" action="refresh" tooltip="刷新" @click="emit('refresh')"/>
          </slot>
        </template>
      </SchemaForm>
    </div>
    <div v-if="$slots.right" class="filter-bar__right">
      <slot name="right"/>
    </div>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.filter-bar__left,
.filter-bar__right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.filter-bar--compact {
  margin-bottom: 0;
}

.filter-bar--compact .filter-bar__left {
  flex-basis: auto;
}

.filter-bar__left {
  flex: 1 1 480px;
  min-width: 0;
}

.filter-bar__form {
  flex: 1 1 auto;
  min-width: 0;
}
</style>
