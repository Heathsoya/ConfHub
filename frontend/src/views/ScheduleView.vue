<template>
  <div class="page-card public-page">
    <div class="page-head">
      <div>
        <h2>会议日程</h2>
        <p class="sub">按日期分组的会议环节与住宿安排</p>
      </div>
    </div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else>
      <el-empty v-if="!days.length" description="日程待公布" />
      <section v-for="day in days" :key="day.date" class="day">
        <h3 class="day-title">{{ day.date }}</h3>
        <div class="item-list">
          <div v-for="item in day.items" :key="item.id" class="item">
            <div class="item-time">
              {{ item.startTime || '—' }}<template v-if="item.endTime"> - {{ item.endTime }}</template>
            </div>
            <div class="item-body">
              <div class="item-head">
                <strong>{{ item.title }}</strong>
                <el-tag size="small" :type="item.itemType === 'ACCOMMODATION' ? 'warning' : 'info'">
                  {{ publicLabel(item.itemType) }}
                </el-tag>
              </div>
              <div v-if="item.location" class="item-location">地点：{{ item.location }}</div>
              <p v-if="item.description" class="item-desc">{{ item.description }}</p>
            </div>
          </div>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getSchedule } from '../api/publicContent'
import { publicLabel } from '../utils/publicLabels'

const loading = ref(false)
const items = ref([])

// 后端已按 item_date + start_time 排序；这里只做日期分组，保持原顺序
const days = computed(() => {
  const map = new Map()
  for (const item of items.value) {
    const date = item.itemDate || '日期待定'
    if (!map.has(date)) {
      map.set(date, [])
    }
    map.get(date).push(item)
  }
  return Array.from(map, ([date, dayItems]) => ({ date, items: dayItems }))
})

async function load() {
  loading.value = true
  try {
    const res = await getSchedule()
    items.value = res.data || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.day {
  margin-top: 24px;
}
.day-title {
  font-size: 17px;
  margin: 0 0 12px;
  padding: 6px 12px;
  background: #ecf5ff;
  border-radius: 6px;
  color: #409eff;
}
.item-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.item {
  display: flex;
  gap: 16px;
  padding: 14px 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}
.item-time {
  flex-shrink: 0;
  width: 120px;
  color: #409eff;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.item-body {
  flex: 1;
  min-width: 0;
}
.item-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.item-location {
  color: #606266;
  font-size: 13px;
  margin-top: 4px;
}
.item-desc {
  color: #909399;
  font-size: 13px;
  margin: 6px 0 0;
  white-space: pre-wrap;
  word-break: break-word;
}

@media (max-width: 640px) {
  .item {
    flex-direction: column;
    gap: 6px;
  }
  .item-time {
    width: auto;
  }
}
</style>
