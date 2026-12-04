<template>
  <div class="page-card registrations-page">
    <div class="page-head">
      <div>
        <h2>报名管理</h2>
        <p class="sub">参会报名列表；筛选条件会同时用于 CSV 导出。</p>
      </div>
      <el-button @click="exportCsv">导出 CSV</el-button>
    </div>

    <div class="toolbar">
      <el-input
        v-model="query"
        placeholder="搜索姓名、邮箱或单位"
        clearable
        @keyup.enter="search"
        @clear="search"
      />
      <el-select v-model="type" placeholder="全部类型" clearable @change="search">
        <el-option
          v-for="option in typeOptions"
          :key="option.value"
          :label="option.label"
          :value="option.value"
        />
      </el-select>
      <el-button type="primary" :loading="loading" @click="search">搜索</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border empty-text="暂无报名记录">
      <el-table-column prop="id" label="编号" width="80" />
      <el-table-column prop="name" label="姓名" width="120" />
      <el-table-column prop="email" label="邮箱" min-width="200" />
      <el-table-column prop="phone" label="电话" width="130" />
      <el-table-column prop="workUnit" label="单位" min-width="170" />
      <el-table-column prop="postalCode" label="邮编" width="90" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ publicLabel(row.attendeeType) }}</template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
      <el-table-column label="报名时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { listRegistrations, registrationExportUrl } from '../api/adminRegistration'
import { formatDateTime } from '../utils/format'
import { publicLabel } from '../utils/publicLabels'

const typeOptions = [
  { value: 'GENERAL', label: '普通参会' },
  { value: 'STUDENT', label: '学生' },
  { value: 'AUTHOR', label: '论文作者' },
  { value: 'EXPERT', label: '评审/报告专家' }
]

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 20
const query = ref('')
const type = ref('')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await listRegistrations({
      q: query.value.trim() || undefined,
      type: type.value || undefined,
      page: page.value,
      size
    })
    const data = res.data || {}
    rows.value = data.items || []
    total.value = data.total || 0
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

// CSV 走后端直链下载，浏览器自动携带 Session Cookie
function exportCsv() {
  window.open(
    registrationExportUrl({ q: query.value.trim(), type: type.value }),
    '_blank'
  )
}

onMounted(load)
</script>

<style scoped>
.registrations-page {
  max-width: 1240px;
}
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.toolbar .el-input {
  max-width: 320px;
}
.toolbar .el-select {
  width: 160px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
