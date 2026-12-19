<!--
  系统设置

  用户 / 角色权限 / 环境 / Git 仓库 / 字典管理已对接真实后端接口；
  环境变量因后端未提供 Controller 使用静态演示数据。
  @Author ByDWL
-->
<script lang="ts" setup>
type SettingsTab = 'users' | 'roles' | 'environments' | 'variables' | 'git' | 'dicts'

const activeTab = ref<SettingsTab>('users')
</script>

<template>
  <div class="page">
    <PageHeader description="用户、角色权限、环境、变量、Git 仓库与数据字典" title="系统设置"/>

    <a-alert
        class="settings-alert"
        description="用户管理、角色权限、环境配置、Git 仓库、字典管理已对接后端 system 域真实接口；环境变量后端暂无 Controller，使用静态演示数据。"
        message="接口对接状态"
        show-icon
        type="info"
    />

    <a-tabs v-model:active-key="activeTab">
      <a-tab-pane key="users">
        <template #tab>
          <span class="tab-label"><UserOutlined/> 用户管理</span>
        </template>
        <UserManagementTab/>
      </a-tab-pane>

      <a-tab-pane key="roles">
        <template #tab>
          <span class="tab-label"><TeamOutlined/> 角色权限</span>
        </template>
        <RolePermissionTab/>
      </a-tab-pane>

      <a-tab-pane key="environments">
        <template #tab>
          <span class="tab-label"><GlobalOutlined/> 环境配置</span>
        </template>
        <EnvironmentTab/>
      </a-tab-pane>

      <a-tab-pane key="variables">
        <template #tab>
          <span class="tab-label"><KeyOutlined/> 环境变量</span>
        </template>
        <EnvVariableTab/>
      </a-tab-pane>

      <a-tab-pane key="git">
        <template #tab>
          <span class="tab-label"><GithubOutlined/> Git 仓库</span>
        </template>
        <GitRepositoryTab/>
      </a-tab-pane>

      <a-tab-pane key="dicts">
        <template #tab>
          <span class="tab-label"><BookOutlined/> 字典管理</span>
        </template>
        <DictManagementTab/>
      </a-tab-pane>
    </a-tabs>
  </div>
</template>

<style scoped>
.settings-alert {
  margin-bottom: 8px;
}

.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
</style>
