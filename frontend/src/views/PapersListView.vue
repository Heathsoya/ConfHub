<template>
  <div class="page-card papers-page">
    <div class="page-head">
      <div>
        <h2>我的论文</h2>
        <p class="sub">
          包含草稿和已提交论文；搜索支持英文全文检索和中文标题/摘要/关键词。
        </p>
      </div>
      <el-button type="primary" @click="router.push('/papers/new')">新建论文</el-button>
    </div>

    <div class="toolbar">
      <el-input
        v-model="query"
        placeholder="搜索标题、摘要、关键词或论文编号"
        clearable
        @keyup.enter="load"
        @clear="load"
      />
      <el-select v-model="status" placeholder="全部状态" clearable @change="load">
        <el-option label="草稿" value="DRAFT" />
        <el-option label="已提交" value="SUBMITTED" />
        <el-option label="待提交修改稿" value="REVISION_REQUESTED" />
      </el-select>
      <el-button :loading="loading" @click="load">搜索</el-button>
    </div>

    <el-table
      v-loading="loading"
      :data="rows"
      row-key="id"
      border
      empty-text="还没有论文，点击右上角新建"
    >
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="expand">
            <p><strong>中文摘要：</strong>{{ displayText(row.abstractZh) }}</p>
            <p><strong>英文摘要：</strong>{{ displayText(row.abstractEn) }}</p>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="paperNo" label="编号" width="150" />
      <el-table-column prop="typeName" label="类型" width="100" />
      <el-table-column label="标题 / 摘要" min-width="300">
        <template #default="{ row }">
          <div class="paper-title">{{ row.titleZh || row.titleEn || '未填写标题' }}</div>
          <div v-if="row.titleZh && row.titleEn" class="paper-title-en">{{ row.titleEn }}</div>
          <div class="paper-abstract">
            {{ truncate(row.abstractZh || row.abstractEn || '摘要未填写', 90) }}
          </div>
        </template>
      </el-table-column>
      <el-table-column label="作者" min-width="160">
        <template #default="{ row }">{{ row.authorNames || '未填写' }}</template>
      </el-table-column>
      <el-table-column label="关键词" width="90" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.status === 'DRAFT' && row.keywordCount < 3" type="warning" size="small">
            {{ row.keywordCount }}
          </el-tag>
          <span v-else>{{ row.keywordCount }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">
            {{ row.statusName || row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.submittedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/papers/${row.id}`)">预览</el-button>
          <el-button link @click="downloadMain(row)">下载</el-button>
          <el-button
            v-if="row.status === 'DRAFT'"
            link
            type="primary"
            @click="router.push(`/papers/${row.id}/edit`)"
          >
            修改
          </el-button>
          <el-button v-if="row.status === 'DRAFT'" link type="danger" @click="remove(row)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deletePaper, getPaper, listPapers, paperFileUrl } from '../api/paper'
import { formatDateTime, truncate } from '../utils/format'

const router = useRouter()
const rows = ref([])
const query = ref('')
const status = ref('')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await listPapers({
      q: query.value.trim() || undefined,
      status: status.value || undefined
    })
    rows.value = res.data || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

function displayText(value) {
  return value && value.trim() ? value : '未填写'
}

function statusType(code) {
  if (code === 'DRAFT') return 'warning'
  if (code === 'SUBMITTED') return 'primary'
  if (code === 'REVISION_REQUESTED') return 'warning'
  if (code === 'ACCEPTED') return 'success'
  if (code === 'REJECTED') return 'danger'
  return 'info'
}

async function downloadMain(row) {
  try {
    const res = await getPaper(row.id)
    const main = (res.data.files || []).find((file) => file.fileType === 'MAIN')
    if (!main) {
      ElMessage.warning('这篇论文还没有上传正文文件')
      return
    }
    window.open(paperFileUrl(row.id, main.id, true), '_blank')
  } catch {
    // 全局拦截器已提示错误
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除论文「${row.paperNo}」吗？删除后不可恢复。`,
      '删除草稿',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    await deletePaper(row.id)
    ElMessage.success('草稿已删除')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

onMounted(load)
</script>

<style scoped>
.papers-page {
  max-width: 1280px;
}
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.toolbar .el-input {
  max-width: 360px;
}
.toolbar .el-select {
  width: 140px;
}
.paper-title {
  font-weight: 600;
}
.paper-title-en {
  color: #606266;
  font-size: 13px;
  margin-top: 2px;
}
.paper-abstract {
  color: #909399;
  font-size: 12px;
  margin-top: 4px;
  line-height: 1.4;
}
.expand {
  padding: 4px 16px 8px;
}
.expand p {
  margin: 6px 0;
  white-space: pre-wrap;
}
</style>
