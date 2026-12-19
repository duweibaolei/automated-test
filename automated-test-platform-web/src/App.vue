<!--
  应用根组件

  配置 Ant Design Vue 国际化与主题，挂载路由视图
  @Author ByDWL
-->
<script lang="ts" setup>
import 'dayjs/locale/zh-cn'

dayjs.locale('zh-cn')

const theme = {
  token: {
    colorPrimary: COLOR_PRIMARY,
    borderRadius: 6,
    colorBgLayout: COLOR_BG_LAYOUT,
  },
}
</script>

<template>
  <a-config-provider :locale="zhCN" :theme="theme">
    <a-app>
      <router-view/>
    </a-app>
  </a-config-provider>
</template>
