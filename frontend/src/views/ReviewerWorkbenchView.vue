<template>
  <div class="page-card workbench-page">
    <div class="page-head">
      <div>
        <h2>评审工作台</h2>
        <p class="sub">查看分配给您的论文，提交结构化评审；已提交的评审只读。</p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>

    <el-table
      v-loading="loading"
      :data="items"
      border
      empty-text="暂无评审任务"
    >
      <el-table-column prop="paperNo" label="论文编号" width="150" />
      <el-table-column label="标题" min-width="260">
        <template #default="{ row }">
          <div class="paper-title">{{ row.titleZh || row.titleEn || '未填写标题' }}</div>
          <div v-if="row.titleZh && row.titleEn" class="paper-sub">{{ row.titleEn }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="typeName" label="类型" width="100" />
      <el-table-column prop="keywords" label="关键词" min-width="180">
        <template #default="{ row }">{{ row.keywords || '未填写' }}</template>
      </el-table-column>
      <el-table-column label="分配时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.assignedAt) }}</template>
      </el-table-column>
      <el-table-column label="任务状态" width="100">
        <template #default="{ row }">
          <el-tag :type="assignmentStatusType(row.assignmentStatus)" size="small">
            {{ assignmentStatusLabel(row.assignmentStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="论文状态" width="120">
        <template #default="{ row }">
          <el-tag :type="paperStatusType(row.paperStatus)" size="small">
            {{ row.paperStatusName }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="open(row)">
            {{ row.assignmentStatus === 'SUBMITTED' ? '查看评审' : '评审' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getReviewWorkbench } from '../api/review'
import { formatDateTime } from '../utils/format'

const router = useRouter()
const items = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await getReviewWorkbench()
    items.value = res.data || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

function open(row) {
  router.push(`/reviewer/assignments/${row.assignmentId}`)
}

function assignmentStatusLabel(status) {
  if (status === 'ASSIGNED') return '待评审'
  if (status === 'SUBMITTED') return '已提交'
  if (status === 'DECLINED') return '已拒绝'
  return status
}

function assignmentStatusType(status) {
  if (status === 'ASSIGNED') return 'warning'
  if (status === 'SUBMITTED') return 'success'
  return 'info'
}

function paperStatusType(status) {
  if (status === 'DRAFT') return 'warning'
  if (status === 'SUBMITTED') return 'primary'
  if (status === 'UNDER_REVIEW') return 'warning'
  if (status === 'ACCEPTED') return 'success'
  if (status === 'REJECTED') return 'danger'
  if (status === 'FINAL_SUBMITTED') return 'success'
  return 'info'
}

onMounted(load)
</script>

<style scoped>
.workbench-page {
  max-width: 1280px;
}
.paper-title {
  font-weight: 600;
}
.paper-sub {
  color: #909399;
  font-size: 12px;
  margin-top: 2px;
}
</style>
