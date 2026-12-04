<template>
  <div class="page-card public-page">
    <div class="page-head">
      <div>
        <h2>主题报告</h2>
        <p class="sub">主题报告与专题报告安排，可下载报告 PPT</p>
      </div>
    </div>

    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else>
      <el-empty v-if="!reports.length" description="报告安排待公布" />
      <div class="report-list">
        <el-card v-for="report in reports" :key="report.id" shadow="hover" class="report-card">
          <div class="report-head">
            <el-avatar :size="56" :src="report.expertPhotoUrl || undefined" class="report-photo">
              {{ (report.expertName || '?').charAt(0) }}
            </el-avatar>
            <div class="report-heading">
              <div class="report-title">{{ report.title }}</div>
              <div class="report-speaker">
                {{ report.expertName }}
                <el-tag size="small" :type="report.reportType === 'KEYNOTE' ? 'primary' : 'success'">
                  {{ reportTypeLabel(report.reportType) }}
                </el-tag>
                <el-tag v-if="report.topicName" size="small" type="info">{{ report.topicName }}</el-tag>
              </div>
            </div>
            <el-link
              v-if="report.pptUrl"
              type="primary"
              :href="report.pptUrl"
              target="_blank"
            >
              下载 PPT
            </el-link>
          </div>
          <p v-if="report.summary" class="report-summary">{{ report.summary }}</p>
          <div class="report-meta">
            <span v-if="report.startAt">时间：{{ timeRange(report) }}</span>
            <span v-if="report.location">地点：{{ report.location }}</span>
          </div>
        </el-card>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getReports } from '../api/publicContent'
import { formatDateTime } from '../utils/format'
import { reportTypeLabel } from '../utils/publicLabels'

const loading = ref(false)
const reports = ref([])

function timeRange(report) {
  const start = formatDateTime(report.startAt)
  const end = report.endAt ? formatDateTime(report.endAt) : ''
  return end ? `${start} - ${end}` : start
}

async function load() {
  loading.value = true
  try {
    const res = await getReports()
    reports.value = res.data || []
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.report-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.report-head {
  display: flex;
  align-items: flex-start;
  gap: 14px;
}
.report-photo {
  flex-shrink: 0;
  background: #ecf5ff;
  color: #409eff;
}
.report-heading {
  flex: 1;
  min-width: 0;
}
.report-title {
  font-size: 17px;
  font-weight: 600;
  margin-bottom: 6px;
}
.report-speaker {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  color: #606266;
  font-size: 13px;
}
.report-summary {
  color: #606266;
  line-height: 1.7;
  margin: 14px 0 0;
  white-space: pre-wrap;
  word-break: break-word;
}
.report-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  margin-top: 12px;
  color: #909399;
  font-size: 13px;
}
</style>
