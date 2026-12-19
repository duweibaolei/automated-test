<!--
  未找到页面（404）

  @Author ByDWL
-->
<script lang="ts" setup>
import {ROUTE_PATHS} from '@/constants/route'

const router = useRouter()
</script>

<template>
  <div class="not-found">
    <a-result status="404" sub-title="抱歉，你访问的页面不存在。" title="404">
      <template #extra>
        <ActionButton
            :show-icon="false"
            action="default"
            text="返回工作台"
            type="primary"
            @click="router.replace(ROUTE_PATHS.DASHBOARD)"
        />
      </template>
    </a-result>
  </div>
</template>

<style scoped>
.not-found {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #f5f7fb;
}
</style>
