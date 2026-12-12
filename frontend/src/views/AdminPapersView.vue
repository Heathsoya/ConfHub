<template>
  <div class="page-card admin-papers-page">
    <div class="page-head">
      <div>
        <h2>论文管理</h2>
        <p class="sub">全部投稿论文；支持搜索、状态/类型筛选和分页。</p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>

    <div class="toolbar">
      <el-input
        v-model="query"
        placeholder="搜索标题、摘要、关键词或论文编号"
        clearable
        @keyup.enter="applyFilters"
        @clear="applyFilters"
      />
      <el-select v-model="status" placeholder="全部状态" clearable @change="applyFilters">
        <el-option
          v-for="option in STATUS_OPTIONS"
          :key="option.value"
          :label="option.label"
          :value="option.value"
        />
      </el-select>
      <el-select v-model="type" placeholder="全部类型" clearable @change="applyFilters">
        <el-option
          v-for="item in paperTypes"
          :key="item.code"
          :label="item.nameZh"
          :value="item.code"
        />
      </el-select>
      <el-button :loading="loading" @click="applyFilters">搜索</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border empty-text="没有符合条件的论文">
      <el-table-column prop="paperNo" label="编号" width="150" />
      <el-table-column label="标题" min-width="260">
        <template #default="{ row }">
          <el-link type="primary" :underline="false" class="paper-title" @click="open(row)">
            {{ row.titleZh || row.titleEn || '未填写标题' }}
          </el-link>
          <div v-if="row.titleZh && row.titleEn" class="paper-sub">{{ row.titleEn }}</div>
        </template>
      </el-table-column>
      <el-table-column label="投稿人" min-width="160">
        <template #default="{ row }">
          <div>{{ row.submitterName || row.submitterEmail }}</div>
          <div class="paper-sub">{{ row.submitterEmail }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="typeName" label="类型" width="100" />
      <el-table-column label="作者" min-width="140">
        <template #default="{ row }">{{ row.authorNames || '未填写' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="130">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">
            {{ row.statusName || row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="评审" width="110" align="center">
        <template #default="{ row }">
          <el-link type="primary" :underline="false" @click="open(row)">
            {{ row.reviewCount }} 份
          </el-link>
          <span v-if="row.reviewCount > 0" class="paper-sub">
            收 {{ row.acceptVotes }} / 拒 {{ row.rejectVotes }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.submittedAt) }}</template>
      </el-table-column>
      <el-table-column label="决定" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.decision" :type="decisionType(row.decision)" size="small">
            {{ decisionLabel(row.decision) }}
          </el-tag>
          <span v-else class="paper-sub">未决定</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="open(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="total > 0"
      class="pager"
      background
      layout="total, sizes, prev, pager, next"
      :total="total"
      :current-page="page"
      :page-size="size"
      :page-sizes="[10, 20, 50]"
      @current-change="onPageChange"
      @size-change="onSizeChange"
    />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listAdminPapers } from '../api/adminPaper'
import { listPaperTypes } from '../api/paper'
import { formatDateTime } from '../utils/format'

const STATUS_OPTIONS = [
  { value: 'DRAFT', label: '草稿' },
  { value: 'SUBMITTED', label: '已提交' },
  { value: 'UNDER_REVIEW', label: '送审中' },
  { value: 'REVIEW_RETURNED', label: '评审意见已返回' },
  { value: 'REVISION_REQUESTED', label: '待提交修改稿' },
  { value: 'ACCEPTED', label: '已录用' },
  { value: 'REJECTED', label: '未录用' },
  { value: 'FINAL_SUBMITTED', label: '已提交定稿' }
]

const router = useRouter()
const rows = ref([])
const paperTypes = ref([])
const query = ref('')
const status = ref('')
const type = ref('')
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await listAdminPapers({
      q: query.value.trim() || undefined,
      status: status.value || undefined,
      type: type.value || undefined,
      page: page.value,
      size: size.value
    })
    rows.value = res.data.items || []
    total.value = res.data.total || 0
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

async function loadTypes() {
  try {
    const res = await listPaperTypes()
    paperTypes.value = res.data || []
  } catch {
    // 全局拦截器已提示错误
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

function onSizeChange(value) {
  size.value = value
  page.value = 1
  load()
}

function open(row) {
  router.push(`/admin/papers/${row.id}`)
}

function statusType(code) {
  if (code === 'DRAFT') return 'warning'
  if (code === 'SUBMITTED') return 'primary'
  if (code === 'UNDER_REVIEW') return 'warning'
  if (code === 'REVIEW_RETURNED') return 'info'
  if (code === 'REVISION_REQUESTED') return 'warning'
  if (code === 'ACCEPTED' || code === 'FINAL_SUBMITTED') return 'success'
  if (code === 'REJECTED') return 'danger'
  return 'info'
}

function decisionType(decision) {
  return decision === 'ACCEPTED' ? 'success' : 'danger'
}

function decisionLabel(decision) {
  if (decision === 'ACCEPTED') return '录用'
  if (decision === 'REJECTED') return '未录用'
  return decision
}

onMounted(() => {
  loadTypes()
  load()
})
</script>

<style scoped>
.admin-papers-page {
  max-width: 1400px;
}
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.toolbar .el-input {
  max-width: 360px;
}
.toolbar .el-select {
  width: 160px;
}
.paper-title {
  font-weight: 600;
}
.paper-sub {
  color: #909399;
  font-size: 12px;
  margin-top: 2px;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
