<template>
  <div v-loading="loading" class="page-card alerts-page">
    <div class="page-head">
      <div>
        <h2>提醒</h2>
        <p class="sub">评审专家不足等系统提醒。</p>
      </div>
      <div class="head-actions">
        <el-switch
          v-model="unreadOnly"
          active-text="只看未读"
          @change="applyFilters"
        />
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <el-table :data="items" border empty-text="暂无提醒">
      <el-table-column label="标题" min-width="220">
        <template #default="{ row }">
          <div class="alert-title">{{ row.title }}</div>
          <div v-if="row.relatedPaperId" class="muted">
            关联论文 #{{ row.relatedPaperId }}
            <el-button link type="primary" @click="openPaper(row)">查看</el-button>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="alertType" label="类型" width="160" />
      <el-table-column prop="content" label="内容" min-width="280" />
      <el-table-column label="时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.read ? 'info' : 'warning'" size="small">
            {{ row.read ? '已读' : '未读' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100">
        <template #default="{ row }">
          <el-button v-if="!row.read" link type="primary" @click="markRead(row)">
            标记已读
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="total > 0"
      class="pager"
      background
      layout="total, prev, pager, next"
      :total="total"
      :current-page="page"
      :page-size="size"
      @current-change="onPageChange"
    />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listAdminAlerts, markAdminAlertRead } from '../api/adminPaper'
import { formatDateTime } from '../utils/format'

const router = useRouter()
const items = ref([])
const unreadOnly = ref(false)
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await listAdminAlerts({
      unread: unreadOnly.value,
      page: page.value,
      size: size.value
    })
    items.value = res.data.items || []
    total.value = res.data.total || 0
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

function applyFilters() {
  page.value = 1
  load()
}

function onPageChange(value) {
  page.value = value
  load()
}

async function markRead(row) {
  try {
    await markAdminAlertRead(row.id)
    ElMessage.success('已标记')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

function openPaper(row) {
  router.push(`/admin/papers/${row.relatedPaperId}`)
}

onMounted(load)
</script>

<style scoped>
.alerts-page {
  max-width: 1200px;
}
.head-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}
.alert-title {
  font-weight: 600;
}
.muted {
  color: #909399;
  font-size: 12px;
  margin-top: 2px;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
