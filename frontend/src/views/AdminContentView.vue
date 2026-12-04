<template>
  <div class="page-card admin-content">
    <div class="page-head">
      <div>
        <h2>内容管理</h2>
        <p class="sub">维护会议信息、通知、资料、专家、专题、报告与日程；文件随表单一起上传。</p>
      </div>
    </div>

    <div class="layout">
      <aside class="side">
        <div class="side-group">会议设置</div>
        <button
          v-for="item in settingsMenus"
          :key="item.key"
          class="side-item"
          :class="{ active: active === item.key }"
          @click="active = item.key"
        >
          {{ item.label }}
        </button>
        <div class="side-group">内容发布</div>
        <button
          v-for="item in publishMenus"
          :key="item.key"
          class="side-item"
          :class="{ active: active === item.key }"
          @click="active = item.key"
        >
          {{ item.label }}
        </button>
      </aside>

      <main class="panel">
        <component :is="activeComponent" :key="active" />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import ConferencePanel from '../components/adminContent/ConferencePanel.vue'
import DatesPanel from '../components/adminContent/DatesPanel.vue'
import OrganizersPanel from '../components/adminContent/OrganizersPanel.vue'
import NoticesPanel from '../components/adminContent/NoticesPanel.vue'
import MaterialsPanel from '../components/adminContent/MaterialsPanel.vue'
import ExpertsPanel from '../components/adminContent/ExpertsPanel.vue'
import TopicsPanel from '../components/adminContent/TopicsPanel.vue'
import ReportsPanel from '../components/adminContent/ReportsPanel.vue'
import SchedulePanel from '../components/adminContent/SchedulePanel.vue'

// 两组菜单对应一个路由，避免侧边栏出现过多一级入口。
const settingsMenus = [
  { key: 'conference', label: '会议信息', component: ConferencePanel },
  { key: 'dates', label: '重要日期', component: DatesPanel },
  { key: 'organizers', label: '主办 / 协办', component: OrganizersPanel }
]

const publishMenus = [
  { key: 'notices', label: '通知', component: NoticesPanel },
  { key: 'materials', label: '资料', component: MaterialsPanel },
  { key: 'experts', label: '专家介绍', component: ExpertsPanel },
  { key: 'topics', label: '专题', component: TopicsPanel },
  { key: 'reports', label: '报告', component: ReportsPanel },
  { key: 'schedule', label: '日程', component: SchedulePanel }
]

const panels = [...settingsMenus, ...publishMenus].reduce((map, item) => {
  map[item.key] = item.component
  return map
}, {})

const active = ref('conference')
const activeComponent = computed(() => panels[active.value])
</script>

<style scoped>
.admin-content {
  max-width: 1240px;
}
.layout {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}
.side {
  flex-shrink: 0;
  width: 170px;
  border-right: 1px solid #ebeef5;
  padding-right: 12px;
}
.side-group {
  color: #909399;
  font-size: 12px;
  margin: 14px 0 6px;
  padding-left: 10px;
}
.side-group:first-child {
  margin-top: 0;
}
.side-item {
  display: block;
  width: 100%;
  padding: 9px 12px;
  margin-bottom: 2px;
  text-align: left;
  background: transparent;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  color: #303133;
  font-size: 14px;
}
.side-item:hover {
  background: #f5f7fa;
}
.side-item.active {
  background: #ecf5ff;
  color: #409eff;
  font-weight: 600;
}
.panel {
  flex: 1;
  min-width: 0;
}

@media (max-width: 760px) {
  .layout {
    flex-direction: column;
  }
  .side {
    width: 100%;
    border-right: none;
    border-bottom: 1px solid #ebeef5;
    padding: 0 0 8px;
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
  }
  .side-item {
    width: auto;
    margin: 0;
  }
}
</style>
