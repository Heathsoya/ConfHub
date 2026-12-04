<template>
  <div class="page-card public-page">
    <div class="page-head">
      <div>
        <h2>重要通知</h2>
        <p class="sub">仅显示当前有效期内的通知，紧急通知置顶</p>
      </div>
    </div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else>
      <el-empty v-if="!notices.length" description="暂无有效通知" />
      <div class="notice-list">
        <el-card
          v-for="notice in notices"
          :key="notice.id"
          shadow="never"
          class="notice-card"
          :class="{ urgent: notice.urgent }"
        >
          <div class="notice-head">
            <strong>{{ notice.title }}</strong>
            <el-tag v-if="notice.urgent" type="danger" size="small">紧急</el-tag>
          </div>
          <p v-if="notice.content" class="notice-content">{{ notice.content }}</p>
          <div class="notice-meta">
            <span v-if="notice.publisher">发布人：{{ notice.publisher }}</span>
            <span>发布于 {{ formatDateTime(notice.createdAt) }}</span>
            <span v-if="validityText(notice)">有效期：{{ validityText(notice) }}</span>
            <el-link
              v-if="notice.pdfUrl"
              type="primary"
              :href="notice.pdfUrl"
              target="_blank"
            >
              查看 PDF
            </el-link>
          </div>
        </el-card>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getNotices } from '../api/publicContent'
import { formatDate, formatDateTime } from '../utils/format'

const loading = ref(false)
const notices = ref([])

function validityText(notice) {
  const from = notice.validFrom ? formatDate(notice.validFrom) : ''
  const until = notice.validUntil ? formatDate(notice.validUntil) : ''
  if (from && until) return `${from} 至 ${until}`
  if (from) return `${from} 起`
  if (until) return `至 ${until}`
  return ''
}

async function load() {
  loading.value = true
  try {
    const res = await getNotices()
    notices.value = res.data || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.notice-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.notice-card.urgent {
  border-color: #fbc4c4;
}
.notice-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.notice-content {
  color: #606266;
  line-height: 1.8;
  margin: 12px 0;
  white-space: pre-wrap;
  word-break: break-word;
}
.notice-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  color: #909399;
  font-size: 13px;
}
</style>
