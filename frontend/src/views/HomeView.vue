<template>
  <div class="page-card public-page home">
    <el-skeleton v-if="loading" :rows="8" animated />
    <template v-else>
      <section class="hero">
        <h1>{{ conference?.name || 'ConfHub 学术会议' }}</h1>
        <p class="hero-sub">{{ conference?.venue || '会议场地待公布' }}</p>
        <div class="hero-actions">
          <el-button type="primary" @click="router.push('/attendee-register')">在线报名</el-button>
          <el-button @click="router.push('/cfp')">查看征文通知</el-button>
        </div>
        <p v-if="contactText" class="hero-contact">{{ contactText }}</p>
      </section>

      <section v-if="urgentNotices.length" class="section">
        <h2 class="section-title urgent">紧急通知</h2>
        <el-card v-for="notice in urgentNotices" :key="notice.id" shadow="never" class="urgent-card">
          <div class="notice-head">
            <strong>{{ notice.title }}</strong>
            <el-tag type="danger" size="small">紧急</el-tag>
          </div>
          <p class="pre-wrap">{{ notice.content }}</p>
          <div class="meta">
            <span v-if="notice.publisher">发布：{{ notice.publisher }}</span>
            <span>{{ formatDateTime(notice.createdAt) }}</span>
            <el-link v-if="notice.pdfUrl" type="primary" :href="notice.pdfUrl" target="_blank">
              查看 PDF
            </el-link>
          </div>
        </el-card>
      </section>

      <section v-if="conference?.introduction" class="section">
        <h2 class="section-title">会议简介</h2>
        <p class="pre-wrap intro">{{ conference.introduction }}</p>
      </section>

      <section class="section">
        <div class="section-head">
          <h2 class="section-title">重要日期</h2>
          <el-link type="primary" @click="router.push('/cfp')">征文详情</el-link>
        </div>
        <el-empty v-if="!importantDates.length" description="重要日期待公布" :image-size="72" />
        <ul v-else class="date-list">
          <li v-for="item in importantDates" :key="item.id">
            <span class="date-title">{{ item.title }}</span>
            <span class="date-value">{{ dateRange(item) }}</span>
          </li>
        </ul>
      </section>

      <section class="section">
        <h2 class="section-title">主办与协办</h2>
        <el-empty v-if="!organizers.length" description="单位信息待公布" :image-size="72" />
        <template v-else>
          <div v-for="group in organizerGroups" :key="group.type" class="organizer-group">
            <h3 class="organizer-label">{{ group.label }}</h3>
            <div class="organizer-list">
              <component
                :is="org.websiteUrl ? 'a' : 'div'"
                v-for="org in group.items"
                :key="org.id"
                class="organizer"
                :href="org.websiteUrl || undefined"
                :target="org.websiteUrl ? '_blank' : undefined"
                :rel="org.websiteUrl ? 'noopener' : undefined"
              >
                <img v-if="org.logoUrl" :src="org.logoUrl" :alt="org.name" class="organizer-logo" />
                <span class="organizer-name">{{ org.name }}</span>
              </component>
            </div>
          </div>
        </template>
      </section>

      <section class="section">
        <h2 class="section-title">快速入口</h2>
        <div class="entry-grid">
          <button v-for="entry in entries" :key="entry.path" class="entry" @click="router.push(entry.path)">
            <span class="entry-title">{{ entry.title }}</span>
            <span class="entry-desc">{{ entry.desc }}</span>
          </button>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getHome } from '../api/publicContent'
import { formatDate, formatDateTime } from '../utils/format'
import { publicLabel } from '../utils/publicLabels'

const router = useRouter()
const loading = ref(false)
const conference = ref(null)
const organizers = ref([])
const importantDates = ref([])
const urgentNotices = ref([])

const entries = [
  { path: '/cfp', title: '会议征文', desc: '主题、写作要求与资料下载' },
  { path: '/experts', title: '专家介绍', desc: '主席、委员与主题报告专家' },
  { path: '/reports', title: '主题报告', desc: '报告安排与 PPT' },
  { path: '/schedule', title: '会议日程', desc: '按日期查看环节与住宿' },
  { path: '/notices', title: '重要通知', desc: '最新会议通知' },
  { path: '/attendee-register', title: '在线报名', desc: '登记参会信息' }
]

const contactText = computed(() => {
  const parts = []
  if (conference.value?.contactEmail) parts.push(`邮箱 ${conference.value.contactEmail}`)
  if (conference.value?.contactPhone) parts.push(`电话 ${conference.value.contactPhone}`)
  return parts.length ? `会务联系：${parts.join(' ｜ ')}` : ''
})

// HOST/CO_ORGANIZER 分组；后端已按 display_order 排序
const organizerGroups = computed(() => {
  const groups = []
  for (const type of ['HOST', 'CO_ORGANIZER']) {
    const items = organizers.value.filter((org) => org.organizerType === type)
    if (items.length) {
      groups.push({ type, label: publicLabel(type), items })
    }
  }
  return groups
})

function dateRange(item) {
  const start = item.startAt ? formatDate(item.startAt) : ''
  const end = item.endAt ? formatDate(item.endAt) : ''
  if (!start && !end) return '待公布'
  if (start && end && end !== start) return `${start} 至 ${end}`
  return start || end
}

async function load() {
  loading.value = true
  try {
    const res = await getHome()
    const data = res.data || {}
    conference.value = data.conference || null
    organizers.value = data.organizers || []
    importantDates.value = data.importantDates || []
    urgentNotices.value = data.urgentNotices || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.home {
  max-width: 1080px;
}
.hero {
  text-align: center;
  padding: 24px 12px 8px;
}
.hero h1 {
  margin: 0 0 10px;
  font-size: 34px;
}
.hero-sub {
  color: #606266;
  margin: 0 0 18px;
}
.hero-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
}
.hero-contact {
  margin-top: 16px;
  color: #909399;
  font-size: 13px;
}
.section {
  margin-top: 32px;
}
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.section-title {
  font-size: 20px;
  margin: 0 0 12px;
  padding-left: 10px;
  border-left: 4px solid #409eff;
}
.section-title.urgent {
  border-left-color: #f56c6c;
}
.urgent-card {
  margin-bottom: 12px;
  border-color: #fbc4c4;
}
.notice-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.pre-wrap {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.7;
  margin: 0;
}
.intro {
  color: #606266;
}
.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 10px;
  color: #909399;
  font-size: 13px;
}
.date-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.date-list li {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 4px;
  border-bottom: 1px dashed #ebeef5;
}
.date-list li:last-child {
  border-bottom: none;
}
.date-title {
  color: #303133;
}
.date-value {
  color: #409eff;
  font-weight: 600;
}
.organizer-group {
  margin-bottom: 16px;
}
.organizer-label {
  font-size: 14px;
  color: #909399;
  margin: 0 0 10px;
}
.organizer-list {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}
.organizer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  color: inherit;
  text-decoration: none;
}
.organizer-logo {
  max-width: 120px;
  max-height: 44px;
  object-fit: contain;
}
.organizer-name {
  font-size: 14px;
}
.entry-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}
.entry {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 16px;
  text-align: left;
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.entry:hover {
  border-color: #409eff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.15);
}
.entry-title {
  font-weight: 600;
  font-size: 15px;
}
.entry-desc {
  color: #909399;
  font-size: 12px;
}
</style>
