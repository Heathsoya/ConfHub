<template>
  <div v-loading="loading" class="page-card plan-page">
    <template v-if="paper">
      <div class="page-head">
        <div>
          <h2>评审方案</h2>
          <p class="sub">
            编号 {{ paper.paperNo }} · {{ paper.titleZh || paper.titleEn }} ·
            <el-tag :type="statusType(paper.status)" size="small">
              {{ paper.statusName || paper.status }}
            </el-tag>
            <el-tag v-if="round" :type="roundStatusType(round.status)" size="small">
              {{ round.status }}
            </el-tag>
          </p>
        </div>
        <div class="head-actions">
          <el-button @click="router.push(`/admin/papers/${paper.id}`)">返回详情</el-button>
        </div>
      </div>

      <el-alert
        v-for="warning in warnings"
        :key="warning"
        type="warning"
        :closable="false"
        show-icon
        :title="warning"
        class="warning"
      />

      <el-card v-if="canCreateRound" shadow="never" class="create-card">
        <template #header>
          {{ round ? `创建第 ${round.roundNo + 1} 轮评审方案` : '创建评审方案' }}
        </template>
        <p class="sub">
          论文处于“已提交”状态；{{ round ? '上一轮已完成。' : '' }}
        </p>
        <el-form label-position="top">
          <el-form-item label="目标评审专家数">
            <el-input-number v-model="requiredReviewers" :min="1" :max="5" />
          </el-form-item>
          <el-button
            type="primary"
            :loading="creating"
            :disabled="paper.status !== 'SUBMITTED'"
            @click="createRound"
          >
            {{ round ? `创建第 ${round.roundNo + 1} 轮 DRAFT 方案` : '创建 DRAFT 评审方案' }}
          </el-button>
        </el-form>
      </el-card>

      <template v-if="round">
        <el-descriptions :column="4" border class="summary">
          <el-descriptions-item label="轮次">第 {{ round.roundNo }} 轮</el-descriptions-item>
          <el-descriptions-item label="状态">{{ round.status }}</el-descriptions-item>
          <el-descriptions-item label="目标人数">{{ round.requiredReviewers }}</el-descriptions-item>
          <el-descriptions-item label="已分配">{{ round.assignments.length }}</el-descriptions-item>
        </el-descriptions>

        <div class="toolbar">
          <el-button
            type="primary"
            :loading="autoAssigning"
            :disabled="!isDraft"
            @click="autoAssign"
          >
            自动分配
          </el-button>
          <el-button
            type="success"
            :loading="publishing"
            :disabled="!isDraft || round.assignments.length === 0"
            @click="publish"
          >
            发布评审方案
          </el-button>
          <el-button :disabled="!isDraft" @click="loadRound">刷新</el-button>
        </div>

        <section class="section">
          <h3>已分配专家（{{ round.assignments.length }}）</h3>
          <el-table :data="round.assignments" border empty-text="尚未分配评审专家">
            <el-table-column label="评审专家" min-width="200">
              <template #default="{ row }">
                <strong>{{ row.reviewerName }}</strong>
                <span class="muted">{{ row.reviewerEmail }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="任务状态" width="110" />
            <el-table-column label="来源" width="110">
              <template #default="{ row }">{{ row.auto ? '自动分配' : '手动分配' }}</template>
            </el-table-column>
            <el-table-column label="分配时间" width="170">
              <template #default="{ row }">{{ formatDateTime(row.assignedAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button
                  v-if="isDraft"
                  link
                  type="danger"
                  @click="removeAssignment(row)"
                >
                  移除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section class="section">
          <h3>候选专家</h3>
          <el-table :data="round.candidates" border empty-text="没有候选专家">
            <el-table-column label="评审专家" min-width="200">
              <template #default="{ row }">
                <strong>{{ row.reviewerName }}</strong>
                <span class="muted">{{ row.reviewerEmail }}</span>
                <div v-if="row.workUnit" class="muted">{{ row.workUnit }}</div>
              </template>
            </el-table-column>
            <el-table-column label="关键词命中" width="110" align="center">
              <template #default="{ row }">{{ row.keywordMatches }}</template>
            </el-table-column>
            <el-table-column label="竞标" width="110" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.bidPreference" size="small" :type="bidType(row.bidPreference)">
                  {{ bidLabel(row.bidPreference) }}
                </el-tag>
                <span v-else class="muted">未竞标</span>
              </template>
            </el-table-column>
            <el-table-column label="负载" width="90" align="center">
              <template #default="{ row }">{{ row.currentLoad }} / {{ row.maxPapers }}</template>
            </el-table-column>
            <el-table-column label="评分" width="150" align="center">
              <template #default="{ row }">
                <div><strong>{{ row.score.toFixed(2) }}</strong></div>
                <div class="muted">
                  K {{ row.keywordScore }} + B {{ row.bidScore }} + L {{ row.loadScore }}
                </div>
              </template>
            </el-table-column>
            <el-table-column label="状态" min-width="160">
              <template #default="{ row }">
                <el-tag v-if="row.assigned" size="small" type="success">已分配</el-tag>
                <el-tag v-else-if="row.declaredConflict" size="small" type="danger">
                  已声明冲突
                </el-tag>
                <el-tag v-else-if="row.eligible" size="small" type="primary">可分配</el-tag>
                <el-tag v-else size="small" type="danger">{{ row.reason || '不可分配' }}</el-tag>
                <el-tag v-if="row.sameUnitHint" size="small" type="warning" class="hint-tag">
                  同单位提示
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button
                  v-if="isDraft && !row.assigned"
                  link
                  type="primary"
                  :disabled="!row.eligible"
                  @click="addAssignment(row)"
                >
                  添加
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>
      </template>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  addReviewAssignment,
  autoAssignReviewers,
  createReviewRound,
  getAdminPaper,
  getReviewRound,
  publishReviewRound,
  removeReviewAssignment
} from '../api/adminPaper'
import { formatDateTime } from '../utils/format'

const route = useRoute()
const router = useRouter()
const paperDetail = ref(null)
const round = ref(null)
const loading = ref(false)
const creating = ref(false)
const autoAssigning = ref(false)
const publishing = ref(false)
const requiredReviewers = ref(2)

const paper = computed(() => paperDetail.value?.paper || null)
const isDraft = computed(() => round.value?.status === 'DRAFT')
const warnings = computed(() => round.value?.warnings || [])
// 论文重新提交后，上一轮 COMPLETED 时允许创建下一轮
const canCreateRound = computed(() =>
  paper.value?.status === 'SUBMITTED' &&
  (!round.value || round.value.status === 'COMPLETED'))

async function loadPage() {
  const paperId = Number(route.params.id)
  if (!Number.isFinite(paperId) || paperId <= 0) {
    router.replace('/admin/papers')
    return
  }
  loading.value = true
  try {
    const res = await getAdminPaper(paperId)
    paperDetail.value = res.data
    if (res.data.round) {
      const roundRes = await getReviewRound(paperId, res.data.round.roundId)
      round.value = roundRes.data
    } else {
      round.value = null
    }
  } catch (error) {
    if (error?.response?.status === 404) {
      router.replace('/admin/papers')
    }
  } finally {
    loading.value = false
  }
}

async function loadRound() {
  if (!round.value) {
    return
  }
  try {
    const res = await getReviewRound(paper.value.id, round.value.roundId)
    round.value = res.data
  } catch {
    // 全局拦截器已提示错误
  }
}

async function createRound() {
  creating.value = true
  try {
    const res = await createReviewRound(paper.value.id, {
      requiredReviewers: requiredReviewers.value
    })
    round.value = res.data
    ElMessage.success('评审方案已创建')
  } catch {
    // 全局拦截器已提示错误
  } finally {
    creating.value = false
  }
}

async function autoAssign() {
  autoAssigning.value = true
  try {
    const res = await autoAssignReviewers(paper.value.id, round.value.roundId)
    round.value = res.data
    ElMessage.success('自动分配完成')
  } catch {
    // 全局拦截器已提示错误
  } finally {
    autoAssigning.value = false
  }
}

async function addAssignment(candidate) {
  try {
    const res = await addReviewAssignment(
      paper.value.id, round.value.roundId, candidate.reviewerId)
    round.value = res.data
    ElMessage.success('已添加评审专家')
  } catch {
    // 全局拦截器已提示错误
  }
}

async function removeAssignment(assignment) {
  try {
    await ElMessageBox.confirm(
      `确定移除评审专家「${assignment.reviewerName}」吗？`,
      '移除分配',
      { type: 'warning', confirmButtonText: '移除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    const res = await removeReviewAssignment(
      paper.value.id, round.value.roundId, assignment.assignmentId)
    round.value = res.data
    ElMessage.success('已移除')
  } catch {
    // 全局拦截器已提示错误
  }
}

async function publish() {
  try {
    await ElMessageBox.confirm(
      '发布后评审专家可见任务，论文进入送审中；确定发布吗？',
      '发布评审方案',
      { type: 'warning', confirmButtonText: '发布', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  publishing.value = true
  try {
    await publishReviewRound(paper.value.id, round.value.roundId)
    ElMessage.success('评审方案已发布')
    await loadPage()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    publishing.value = false
  }
}

function statusType(code) {
  if (code === 'SUBMITTED') return 'primary'
  if (code === 'UNDER_REVIEW') return 'warning'
  if (code === 'REVISION_REQUESTED') return 'warning'
  if (code === 'REVIEW_RETURNED') return 'info'
  if (code === 'ACCEPTED' || code === 'FINAL_SUBMITTED') return 'success'
  if (code === 'REJECTED') return 'danger'
  return 'info'
}

function bidLabel(code) {
  const labels = {
    EAGER: '很想审',
    WILLING: '愿意审',
    NEUTRAL: '中立',
    RELUCTANT: '不太想审'
  }
  return labels[code] || code
}

function bidType(code) {
  if (code === 'EAGER') return 'success'
  if (code === 'WILLING') return 'primary'
  if (code === 'RELUCTANT') return 'warning'
  return 'info'
}

function roundStatusType(code) {
  if (code === 'DRAFT') return 'info'
  if (code === 'PUBLISHED') return 'warning'
  if (code === 'COMPLETED') return 'success'
  return 'info'
}

onMounted(loadPage)
</script>

<style scoped>
.plan-page {
  max-width: 1300px;
}
.head-actions {
  display: flex;
  gap: 8px;
}
.warning {
  margin-bottom: 10px;
}
.create-card {
  margin-top: 16px;
}
.summary {
  margin: 16px 0;
}
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.section {
  margin-top: 20px;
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
.hint-tag {
  margin-left: 6px;
}
</style>
