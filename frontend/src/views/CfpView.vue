<template>
  <div class="page-card public-page">
    <el-skeleton v-if="loading" :rows="8" animated />
    <template v-else>
      <div class="page-head">
        <div>
          <h2>会议征文</h2>
          <p class="sub">{{ conference?.name || 'ConfHub 学术会议' }}</p>
        </div>
        <el-button type="primary" @click="goSubmit">我要投稿</el-button>
      </div>

      <section v-if="conference?.introduction" class="section">
        <h3>会议主题</h3>
        <p class="pre-wrap">{{ conference.introduction }}</p>
      </section>

      <section class="section">
        <h3>论文写作要求</h3>
        <p v-if="conference?.cfpText" class="pre-wrap">{{ conference.cfpText }}</p>
        <el-empty v-else description="写作要求待公布" :image-size="72" />
      </section>

      <section class="section">
        <h3>重要日期</h3>
        <el-empty v-if="!importantDates.length" description="重要日期待公布" :image-size="72" />
        <el-table v-else :data="importantDates" border>
          <el-table-column prop="title" label="事项" min-width="180" />
          <el-table-column label="时间" min-width="240">
            <template #default="{ row }">{{ dateRange(row) }}</template>
          </el-table-column>
        </el-table>
      </section>

      <section class="section">
        <h3>征文专题</h3>
        <el-empty v-if="!topics.length" description="专题待公布" :image-size="72" />
        <div v-else class="topic-grid">
          <div v-for="topic in topics" :key="topic.id" class="topic-card">
            <div class="topic-head">
              <strong>{{ topic.name }}</strong>
              <el-tag size="small" type="info">{{ topic.reportCount }} 场报告</el-tag>
            </div>
            <p v-if="topic.description" class="topic-desc">{{ topic.description }}</p>
          </div>
        </div>
      </section>

      <section class="section">
        <h3>征文资料下载</h3>
        <el-empty v-if="!materials.length" description="暂无资料" :image-size="72" />
        <div v-else class="material-list">
          <div v-for="material in materials" :key="material.id" class="material">
            <div>
              <div class="material-title">{{ material.title }}</div>
              <div v-if="material.description" class="material-desc">{{ material.description }}</div>
              <div class="material-meta">{{ material.fileName }} · {{ formatFileSize(material.fileSize) }}</div>
            </div>
            <el-link type="primary" :href="material.downloadUrl" target="_blank">下载</el-link>
          </div>
        </div>
      </section>

      <div class="submit-banner">
        <div>
          <strong>准备好投稿了吗？</strong>
          <p class="sub">注册后即可在线创建论文、上传文件并提交送审。</p>
        </div>
        <el-button type="primary" size="large" @click="goSubmit">进入投稿系统</el-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getCfp } from '../api/publicContent'
import { useAuthStore } from '../stores/auth'
import { formatDate, formatFileSize } from '../utils/format'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const conference = ref(null)
const importantDates = ref([])
const topics = ref([])
const materials = ref([])

function dateRange(item) {
  const start = item.startAt ? formatDate(item.startAt) : ''
  const end = item.endAt ? formatDate(item.endAt) : ''
  if (!start && !end) return '待公布'
  if (start && end && end !== start) return `${start} 至 ${end}`
  return start || end
}

// 投稿入口：已登录直接进新建页；未登录先去登录，登录成功后回到新建页
function goSubmit() {
  if (auth.isLoggedIn) {
    router.push('/papers/new')
  } else {
    router.push({ name: 'login', query: { redirect: '/papers/new' } })
  }
}

async function load() {
  loading.value = true
  try {
    const res = await getCfp()
    const data = res.data || {}
    conference.value = data.conference || null
    importantDates.value = data.importantDates || []
    topics.value = data.topics || []
    materials.value = data.materials || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.section {
  margin-top: 28px;
}
.section h3 {
  margin: 0 0 12px;
  font-size: 18px;
  padding-left: 10px;
  border-left: 4px solid #409eff;
}
.pre-wrap {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
  margin: 0;
  color: #606266;
}
.topic-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
}
.topic-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 14px;
  background: #fafafa;
}
.topic-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.topic-desc {
  margin: 8px 0 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
}
.material-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.material {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 14px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}
.material-title {
  font-weight: 600;
}
.material-desc {
  color: #606266;
  font-size: 13px;
  margin-top: 2px;
}
.material-meta {
  color: #909399;
  font-size: 12px;
  margin-top: 2px;
}
.submit-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 36px;
  padding: 20px 24px;
  background: #ecf5ff;
  border-radius: 8px;
}
.submit-banner .sub {
  margin: 4px 0 0;
}
</style>
