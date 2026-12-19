<!--
  工作台

  跨域聚合视图，后端暂无聚合接口，展示静态演示数据
  @Author ByDWL
-->
<script lang="ts" setup>
import {ROUTE_PATHS} from '@/constants/route'

const router = useRouter()
const authStore = useAuthStore()

const iconMap: Record<string, Component> = {
  search: FileSearchOutlined,
  experiment: ExperimentOutlined,
  thunderbolt: ThunderboltOutlined,
  report: FileTextOutlined,
}

function go(path: string): void {
  router.push(path)
}
</script>

<template>
  <div class="page">
    <StaticDataAlert feature="工作台聚合数据"/>

    <section class="welcome">
      <div>
        <h1 class="welcome__title">欢迎使用 DeltaTest，{{ authStore.displayName }}</h1>
        <p class="welcome__desc">
          双模式驱动的 Web 自动化测试平台 —
          变更驱动的自动回归与灵活的手动测试并行运行，共用同一套用例资产与执行引擎
        </p>
      </div>
      <div class="welcome__actions">
        <ActionButton
            :show-icon="false"
            action="default"
            ghost
            text="查看变更分析"
            type="primary"
            @click="go(ROUTE_PATHS.ANALYSIS)"
        />
        <ActionButton
            :show-icon="false"
            action="default"
            ghost
            text="创建测试任务"
            @click="go(ROUTE_PATHS.TASKS)"
        />
      </div>
    </section>

    <div class="stat-grid">
      <StatCard
          v-for="stat in DASHBOARD_STATS"
          :key="stat.key"
          :extra="stat.extra"
          :label="stat.label"
          :value="stat.value"
      >
        <template #icon>
          <component :is="iconMap[stat.icon]"/>
        </template>
      </StatCard>
    </div>

    <SectionCard class="section-card">
      <div class="section-title">业务模块入口</div>
      <div class="module-grid">
        <a-card
            v-for="entry in MODULE_ENTRIES"
            :key="entry.key"
            class="module-card"
            hoverable
            @click="go(entry.path)"
        >
          <div class="module-card__head">
                        <span class="module-card__icon">
                            <component :is="iconMap[entry.icon]"/>
                        </span>
            <ArrowRightOutlined class="module-card__arrow"/>
          </div>
          <h3 class="module-card__title">{{ entry.title }}</h3>
          <p class="module-card__desc">{{ entry.description }}</p>
          <div class="module-card__tags">
            <a-tag v-for="tag in entry.tags" :key="tag" color="blue">{{ tag }}</a-tag>
          </div>
        </a-card>
      </div>
    </SectionCard>

    <SectionCard class="section-card">
      <div class="section-title">最近活动</div>
      <a-list :data-source="RECENT_ACTIVITIES" item-layout="horizontal">
        <template #renderItem="{item}">
          <a-list-item>
            <div class="activity">
              <div class="activity__main">
                <span class="activity__title">{{ item.title }}</span>
                <span class="activity__meta">{{ item.time }} · {{ item.trigger }}</span>
              </div>
              <a-badge :status="item.statusType" :text="item.statusLabel"/>
            </div>
          </a-list-item>
        </template>
      </a-list>
    </SectionCard>
  </div>
</template>

<style scoped>
.welcome {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 28px 32px;
  margin-bottom: 16px;
  color: #fff;
  background: radial-gradient(circle at 85% 20%, rgba(147, 197, 253, 0.35), transparent 40%),
  linear-gradient(120deg, #1e3a8a, #2563eb 55%, #4f46e5);
  border-radius: 14px;
}

.welcome__title {
  margin: 0 0 10px;
  font-size: 22px;
  font-weight: 700;
}

.welcome__desc {
  max-width: 760px;
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.8);
}

.welcome__actions {
  display: flex;
  gap: 8px;
}

.module-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.module-card {
  border-radius: 10px;
  transition: transform 0.18s ease,
  box-shadow 0.18s ease;
}

.module-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.1);
}

.module-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.module-card__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  font-size: 18px;
  color: #2563eb;
  background: #eff6ff;
  border-radius: 10px;
}

.module-card__arrow {
  color: rgba(0, 0, 0, 0.3);
}

.module-card__title {
  margin: 0 0 8px;
  font-size: 15px;
  font-weight: 600;
}

.module-card__desc {
  min-height: 66px;
  margin: 0 0 12px;
  font-size: 12px;
  line-height: 1.7;
  color: rgba(0, 0, 0, 0.55);
}

.activity {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  gap: 12px;
}

.activity__main {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.activity__title {
  font-size: 13px;
}

.activity__meta {
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}
</style>
