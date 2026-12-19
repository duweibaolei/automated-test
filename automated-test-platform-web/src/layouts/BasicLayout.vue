<!--
  基础布局

  侧边栏 + 顶栏 + 内容区
  @Author ByDWL
-->
<script lang="ts" setup>
const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()

const selectedKeys = computed(() => [route.path])

// 按权限码过滤菜单，分组内无可见项时整组隐藏
const visibleMenuGroups = computed(() =>
    MENU_GROUPS.map((group) => ({
      ...group,
      items: group.items.filter((item) => authStore.hasPermission(item.permission)),
    })).filter((group) => group.items.length > 0),
)

onMounted(() => {
  void authStore.loadPermissions()
})

function handleMenuClick({key}: { key: string | number }): void {
  const path = String(key)
  if (path !== route.path) {
    router.push(path)
  }
}
</script>

<template>
  <a-layout class="app-layout">
    <a-layout-sider
        v-model:collapsed="appStore.sidebarCollapsed"
        :collapsed-width="72"
        :trigger="null"
        :width="228"
        class="app-sider"
        collapsible
        theme="light"
    >
      <div class="brand">
        <span class="brand__mark">D</span>
        <span v-show="!appStore.sidebarCollapsed" class="brand__text">DeltaTest</span>
      </div>
      <a-menu :selected-keys="selectedKeys" class="app-menu" mode="inline" @click="handleMenuClick">
        <a-menu-item-group v-for="group in visibleMenuGroups" :key="group.key" :title="group.label">
          <a-menu-item v-for="item in group.items" :key="item.key">
            <template #icon>
              <component :is="item.icon"/>
            </template>
            <span class="menu-label">{{ item.label }}</span>
            <a-badge
                v-if="appStore.menuBadges[item.key]"
                :count="appStore.menuBadges[item.key]"
                class="menu-badge"
            />
          </a-menu-item>
        </a-menu-item-group>
      </a-menu>
    </a-layout-sider>

    <a-layout class="app-main">
      <AppHeader/>
      <a-layout-content class="app-content">
        <router-view v-slot="{Component}">
          <transition mode="out-in" name="page-fade">
            <component :is="Component"/>
          </transition>
        </router-view>
      </a-layout-content>
    </a-layout>
  </a-layout>
</template>

<style scoped>
.app-layout {
  height: 100vh;
  overflow: hidden;
}

.app-sider {
  border-right: 1px solid #e8edf5;
  box-shadow: 0 0 1px rgba(15, 23, 42, 0.08);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 56px;
  padding: 0 18px;
  overflow: hidden;
  border-bottom: 1px solid #f0f3f9;
}

.brand__mark {
  display: inline-flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  font-size: 16px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #2563eb, #7c3aed);
  border-radius: 8px;
}

.brand__text {
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
  white-space: nowrap;
}

.app-menu {
  height: calc(100vh - 56px);
  padding: 8px 0 24px;
  overflow-y: auto;
  border-inline-end: none;
}

.menu-label {
  flex: 1;
}

.menu-badge {
  margin-left: 8px;
}

.app-main {
  min-width: 0;
}

.app-content {
  height: calc(100vh - 56px);
  overflow-y: auto;
  background: #f5f7fb;
}

.page-fade-enter-active,
.page-fade-leave-active {
  transition: opacity 0.16s ease;
}

.page-fade-enter-from,
.page-fade-leave-to {
  opacity: 0;
}

:deep(.ant-menu-item-group-title) {
  padding-top: 12px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.4);
}
</style>
