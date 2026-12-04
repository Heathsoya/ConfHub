<template>
  <div v-loading="loading" class="page-card stats-page">
    <div class="page-head">
      <div>
        <h2>统计看板</h2>
        <p class="sub">投稿趋势、录用率和专家负载排名。</p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>

    <template v-if="stats">
      <div class="cards">
        <div class="stat-card">
          <div class="stat-label">已决定论文</div>
          <div class="stat-value">{{ stats.decisionStats.decidedCount }}</div>
        </div>
        <div class="stat-card accepted">
          <div class="stat-label">录用</div>
          <div class="stat-value">{{ stats.decisionStats.acceptedCount }}</div>
        </div>
        <div class="stat-card rejected">
          <div class="stat-label">未录用</div>
          <div class="stat-value">{{ stats.decisionStats.rejectedCount }}</div>
        </div>
        <div class="stat-card rate">
          <div class="stat-label">录用率</div>
          <div class="stat-value">{{ stats.decisionStats.acceptanceRate }}%</div>
        </div>
      </div>

      <section class="section">
        <h3>投稿趋势（按月）</h3>
        <el-table :data="stats.submissionTrend" border empty-text="暂无投稿数据">
          <el-table-column prop="month" label="月份" width="160" />
          <el-table-column prop="paperCount" label="投稿数" width="120" />
        </el-table>
      </section>

      <section class="section">
        <h3>专家负载排名</h3>
        <el-table :data="stats.reviewerLoad" border empty-text="暂无评审分配">
          <el-table-column prop="loadRank" label="排名" width="80" />
          <el-table-column label="评审专家" min-width="200">
            <template #default="{ row }">
              <strong>{{ row.reviewerName }}</strong>
              <span class="muted">{{ row.email }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="pendingCount" label="待评审" width="100" />
          <el-table-column prop="completedCount" label="已完成" width="100" />
          <el-table-column prop="totalCount" label="总计" width="100" />
        </el-table>
      </section>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getAdminStats } from '../api/adminPaper'

const stats = ref(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await getAdminStats()
    stats.value = res.data
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.stats-page {
  max-width: 1100px;
}
.cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin: 20px 0 8px;
}
.stat-card {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 18px 20px;
  border-left: 4px solid #909399;
}
.stat-card.accepted {
  border-left-color: #67c23a;
}
.stat-card.rejected {
  border-left-color: #f56c6c;
}
.stat-card.rate {
  border-left-color: #409eff;
}
.stat-label {
  color: #909399;
  font-size: 13px;
}
.stat-value {
  font-size: 28px;
  font-weight: 600;
  margin-top: 6px;
}
.section {
  margin-top: 24px;
}
.section h3 {
  font-size: 16px;
  margin: 0 0 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}
.muted {
  color: #909399;
  font-size: 12px;
  margin-left: 6px;
}
</style>
