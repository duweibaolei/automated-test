<!--
  字典管理标签页

  已对接真实后端动作：system.query、system.command（resource=dict）
  注意：后端仅提供字典数据的新增/删除，不提供更新接口。
  本组件只保留选中类型、刷新联动等编排逻辑，状态与请求见 useDictManagement。
  @Author ByDWL
-->
<script lang="ts" setup>
const {dictTypes, dictData} = useDictManagement()

const {
  types,
  typeTotal,
  typePageNum,
  typePageSize,
  filters,
  loadingTypes,
  selectedTypeId,
  selectedTypeName,
  typeModalOpen,
  editingType,
  submitting,
  handleTypeSearch,
  handleTypePageChange,
  selectType,
  openTypeModal,
  submitTypeForm,
  removeType,
} = dictTypes

const {
  selectedType,
  loadingData,
  dataModalOpen,
  submitting: dataSubmitting,
  openDataModal,
  submitDataForm,
  removeData,
} = dictData
</script>

<template>
  <div>
    <FilterBar
        :fields="DICT_TYPE_FILTER_FIELDS"
        :model="filters"
        :show-reset="false"
        :show-search="false"
        show-refresh
        @refresh="handleTypeSearch"
        @search="handleTypeSearch"
    >
      <template #right>
        <ActionButton action="create" text="新增字典类型" @click="openTypeModal(null)"/>
      </template>
    </FilterBar>

    <a-alert
        class="api-alert"
        description="字典类型与字典数据统一通过 system.query、system.command 操作，resource=dict；字典数据使用 add_data 和 delete_data。后端未提供字典数据更新接口，如需修改请删除后重建。"
        message="本面板已对接真实后端接口"
        show-icon
        type="success"
    />

    <a-row :gutter="16">
      <a-col :lg="8" :xs="24">
        <DictTypePanel
            :loading="loadingTypes"
            :page="typePageNum"
            :page-size="typePageSize"
            :selected-id="selectedTypeId"
            :total="typeTotal"
            :types="types"
            @edit="openTypeModal"
            @remove="removeType"
            @select="selectType"
            @update:page="handleTypePageChange"
        />
      </a-col>
      <a-col :lg="16" :xs="24">
        <DictDataPanel
            :can-create="selectedTypeId !== null"
            :loading="loadingData"
            :selected-type="selectedType"
            :selected-type-name="selectedTypeName"
            @create="openDataModal"
            @remove="removeData"
        />
      </a-col>
    </a-row>

    <DictTypeModal
        v-model:open="typeModalOpen"
        :submitting="submitting"
        :type="editingType"
        @submit="submitTypeForm"
    />
    <DictDataModal
        v-model:open="dataModalOpen"
        :submitting="dataSubmitting"
        :type-name="selectedTypeName"
        @submit="submitDataForm"
    />
  </div>
</template>

<style scoped>
.api-alert {
  margin-bottom: 16px;
}
</style>
