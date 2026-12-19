<!--
  顶部导航栏

  折叠按钮、面包屑、当前用户
  @Author ByDWL
-->
<script lang="ts" setup>
import {ROUTE_NAMES} from '@/constants/route'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()

const today = dayjs().format('YYYY年MM月DD日 dddd')
const isDashboard = computed(() => route.name === ROUTE_NAMES.DASHBOARD)
const initial = computed(() => authStore.displayName.slice(0, 1).toUpperCase())

async function handleMenuClick({key}: { key: string | number }): Promise<void> {
  if (key !== 'logout') {
    return
  }
  await logoutAndRedirect(authStore, router)
}
</script>

<template>
  <a-layout-header class="app-header">
    <div class="app-header__left">
      <a-button class="collapse-btn" type="text" @click="appStore.toggleSidebar">
        <MenuUnfoldOutlined v-if="appStore.sidebarCollapsed"/>
        <MenuFoldOutlined v-else/>
      </a-button>
      <a-breadcrumb class="breadcrumb">
        <a-breadcrumb-item>工作台</a-breadcrumb-item>
        <a-breadcrumb-item v-if="!isDashboard">{{ route.meta.title }}</a-breadcrumb-item>
      </a-breadcrumb>
    </div>
    <div class="app-header__right">
      <span class="today">{{ today }}</span>
      <a-dropdown placement="bottomRight">
        <a class="user-entry" @click.prevent>
          <a-avatar :size="30" class="user-avatar">{{ initial }}</a-avatar>
          <span class="user-name">{{ authStore.displayName }}</span>
        </a>
        <template #overlay>
          <a-menu @click="handleMenuClick">
            <a-menu-item key="profile" disabled>
              <UserOutlined/>
              <span>个人资料（待实现）</span>
            </a-menu-item>
            <a-menu-divider/>
            <a-menu-item key="logout">
              <LogoutOutlined/>
              <span>退出登录</span>
            </a-menu-item>
          </a-menu>
        </template>
      </a-dropdown>
    </div>
  </a-layout-header>
</template>

<style scoped>
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 20px 0 8px;
  line-height: 56px;
  background: #fff;
  border-bottom: 1px solid #e8edf5;
}

.app-header__left,
.app-header__right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.collapse-btn {
  width: 36px;
  height: 36px;
  font-size: 16px;
}

.breadcrumb {
  font-size: 13px;
}

.today {
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  color: rgba(0, 0, 0, 0.85);
  border-radius: 6px;
}

.user-entry:hover {
  background: #f5f7fb;
}

.user-avatar {
  background: #2563eb;
}

.user-name {
  font-size: 13px;
}

@media (max-width: 640px) {
  .today {
    display: none;
  }

  .user-name {
    display: none;
  }
}
</style>
