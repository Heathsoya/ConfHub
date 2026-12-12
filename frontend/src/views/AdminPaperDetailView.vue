<template>
  <div v-loading="loading" class="page-card admin-detail-page">
    <template v-if="detail">
      <div class="page-head">
        <div>
          <h2>{{ paper.titleZh || paper.titleEn || '未填写标题' }}</h2>
          <p class="sub">
            编号 {{ paper.paperNo }} · {{ paper.typeName }} ·
            <el-tag :type="statusType(paper.status)" size="small">
              {{ paper.statusName || paper.status }}
            </el-tag>
            <el-tag v-if="detail.decision" :type="decisionType(detail.decision)" size="small">
              {{ decisionLabel(detail.decision) }}
            </el-tag>
          </p>
        </div>
        <div class="head-actions">
          <el-button
            v-if="paper.status === 'REVIEW_RETURNED'"
            type="warning"
            @click="requestRevision"
          >
            要求修改
          </el-button>
          <el-button @click="router.push(`/admin/papers/${paper.id}/assignments`)">
            评审方案
          </el-button>
          <el-button @click="router.push('/admin/papers')">返回列表</el-button>
        </div>
      </div>

      <el-alert
        v-if="paper.status === 'REVISION_REQUESTED'"
        type="warning"
        :closable="false"
        show-icon
        title="已要求作者修改，等待作者替换正文并重新提交；重新提交后才能创建下一轮评审方案。"
        class="revision-alert"
      />

      <el-descriptions :column="2" border class="summary">
        <el-descriptions-item label="投稿人">
          {{ detail.submitterName || detail.submitterEmail }}
        </el-descriptions-item>
        <el-descriptions-item label="投稿邮箱">{{ detail.submitterEmail }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">
          {{ formatDateTime(paper.submittedAt) }}
        </el-descriptions-item>
        <el-descriptions-item label="评审轮次">
          <template v-if="detail.round">
            第 {{ detail.round.roundNo }} 轮 · {{ detail.round.status }} ·
            目标 {{ detail.round.requiredReviewers }} 位
          </template>
          <span v-else>尚未创建评审方案</span>
        </el-descriptions-item>
      </el-descriptions>

      <section class="section">
        <h3>论文信息</h3>
        <div class="abstract-block">
          <div class="section-label">中文摘要</div>
          <p class="pre-wrap">{{ paper.abstractZh || '未填写' }}</p>
        </div>
        <div class="abstract-block">
          <div class="section-label">英文摘要</div>
          <p class="pre-wrap">{{ paper.abstractEn || '未填写' }}</p>
        </div>

        <h4>作者</h4>
        <div v-for="author in paper.authors" :key="author.id" class="author-item">
          <div class="author-line">
            <strong>{{ author.seqNo }}. {{ author.name }}</strong>
            <span v-if="author.namePinyin" class="muted">{{ author.namePinyin }}</span>
            <el-tag v-if="author.coFirst" size="small" type="success">并列一作</el-tag>
            <el-tag v-if="author.corresponding" size="small" type="warning">
              通讯作者 {{ author.correspondingOrder }}
            </el-tag>
            <span v-if="author.email" class="muted">{{ author.email }}</span>
          </div>
          <div class="affiliations">
            <span
              v-for="affiliation in author.affiliations"
              :key="affiliation.seqNo"
              class="affiliation"
            >
              {{ affiliation.affiliationName }}
              <template v-if="affiliation.postalCode">（{{ affiliation.postalCode }}）</template>
            </span>
          </div>
        </div>

        <h4>关键词</h4>
        <div class="keywords">
          <el-tag v-for="keyword in paper.keywords" :key="keyword.seqNo">
            {{ keyword.keywordZh || '' }}
            <span v-if="keyword.keywordZh && keyword.keywordEn"> / </span>
            {{ keyword.keywordEn || '' }}
          </el-tag>
          <span v-if="paper.keywords.length === 0" class="muted">未填写关键词</span>
        </div>

        <h4>文件</h4>
        <div v-if="mainFile" class="file-row">
          <div>
            <strong>{{ mainFile.originalName }}</strong>
            <span class="muted">{{ formatFileSize(mainFile.sizeBytes) }}</span>
          </div>
          <div>
            <el-button v-if="canPreview(mainFile)" link type="primary" @click="previewFile(mainFile)">
              预览
            </el-button>
            <el-button link @click="downloadFile(mainFile)">下载</el-button>
          </div>
        </div>
        <div v-else class="muted">尚未上传正文</div>
        <div v-for="file in supplements" :key="file.id" class="file-row">
          <div>
            <span>{{ file.originalName }}</span>
            <span class="muted">{{ formatFileSize(file.sizeBytes) }}</span>
          </div>
          <div>
            <el-button v-if="canPreview(file)" link type="primary" @click="previewFile(file)">
              预览
            </el-button>
            <el-button link @click="downloadFile(file)">下载</el-button>
          </div>
        </div>

        <div v-if="detail.finalFileName" class="final-file">
          <h4>作者定稿</h4>
          <div class="file-row">
            <div>
              <strong>{{ detail.finalFileName }}</strong>
              <span class="muted">{{ formatDateTime(detail.finalSubmittedAt) }}</span>
            </div>
            <el-button link type="primary" @click="downloadFinal">下载定稿</el-button>
          </div>
        </div>
      </section>

      <section class="section">
        <h3>评审方案</h3>
        <el-empty
          v-if="!detail.round"
          description="尚未创建评审方案"
          :image-size="50"
        />
        <template v-else>
          <el-descriptions :column="3" border class="summary">
            <el-descriptions-item label="轮次">第 {{ detail.round.roundNo }} 轮</el-descriptions-item>
            <el-descriptions-item label="状态">{{ detail.round.status }}</el-descriptions-item>
            <el-descriptions-item label="目标专家数">
              {{ detail.round.requiredReviewers }}
            </el-descriptions-item>
          </el-descriptions>
          <el-table :data="detail.assignments" border empty-text="尚未分配评审专家">
            <el-table-column prop="roundNo" label="轮次" width="70" />
            <el-table-column label="评审专家" min-width="160">
              <template #default="{ row }">
                {{ row.reviewerName }}
                <span class="muted">{{ row.reviewerEmail }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="任务状态" width="110" />
            <el-table-column label="来源" width="100">
              <template #default="{ row }">{{ row.auto ? '自动分配' : '手动分配' }}</template>
            </el-table-column>
            <el-table-column label="分配时间" width="160">
              <template #default="{ row }">{{ formatDateTime(row.assignedAt) }}</template>
            </el-table-column>
          </el-table>
        </template>
      </section>

      <section class="section">
        <h3>评审意见</h3>
        <el-empty v-if="detail.reviews.length === 0" description="还没有评审意见" :image-size="50" />
        <div v-for="item in detail.reviews" :key="item.assignmentId" class="review-card">
          <div class="review-head">
            <div>
              <strong>{{ item.reviewerName }}</strong>
              <span class="muted">{{ item.reviewerEmail }}</span>
            </div>
            <div>
              <el-tag :type="recommendationType(item.review.recommendation)" size="small">
                {{ recommendationLabel(item.review.recommendation) }}
              </el-tag>
              <span class="muted">{{ formatDateTime(item.review.submittedAt) }}</span>
            </div>
          </div>
          <div class="rating-grid">
            <div v-for="field in REVIEW_FIELDS" :key="field.key" class="rating-item">
              <span class="section-label">{{ field.label }}</span>
              <span>{{ labelOf(field.options, item.review[field.key]) }}</span>
            </div>
          </div>
          <div class="review-text">
            <h4>总体意见</h4>
            <p class="pre-wrap">{{ item.review.comments || '未填写' }}</p>
          </div>
          <div v-if="rejectReasons(item.review).length > 0" class="review-text">
            <h4>拒稿原因</h4>
            <el-tag
              v-for="reason in rejectReasons(item.review)"
              :key="reason"
              type="danger"
              class="reason-tag"
            >
              {{ reason }}
            </el-tag>
          </div>
          <div v-if="item.review.detailedComments" class="review-text">
            <h4>详细意见</h4>
            <p class="pre-wrap">{{ item.review.detailedComments }}</p>
          </div>
        </div>
      </section>

      <section class="section">
        <h3>录用决定</h3>
        <template v-if="detail.decision">
          <el-alert
            :type="detail.decision === 'ACCEPTED' ? 'success' : 'error'"
            :closable="false"
            show-icon
            :title="`${decisionLabel(detail.decision)} · ${formatDateTime(detail.decidedAt)}`"
          />
          <div class="review-text">
            <h4>决定意见</h4>
            <p class="pre-wrap">{{ detail.decisionComment || '无' }}</p>
          </div>
        </template>
        <template v-else-if="paper.status === 'REVIEW_RETURNED'">
          <el-form label-position="top">
            <el-form-item label="决定" required>
              <el-radio-group v-model="decisionForm.decision">
                <el-radio label="ACCEPTED">录用</el-radio>
                <el-radio label="REJECTED">未录用</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="决定意见">
              <el-input
                v-model="decisionForm.comment"
                type="textarea"
                :rows="4"
                placeholder="未录用时必须填写理由"
              />
            </el-form-item>
            <el-button type="primary" :loading="deciding" @click="submitDecision">
              提交决定
            </el-button>
          </el-form>
        </template>
        <el-alert
          v-else
          type="info"
          :closable="false"
          show-icon
          title="评审意见返回后才能做录用决定"
        />
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  adminFinalFileUrl,
  adminPaperFileUrl,
  decideAdminPaper,
  getAdminPaper,
  requestPaperRevision
} from '../api/adminPaper'
import { formatDateTime, formatFileSize } from '../utils/format'
import {
  INNOVATION_OPTIONS,
  INTEGRALITY_OPTIONS,
  LITERARY_OPTIONS,
  OVERALL_ORGANIZATION_OPTIONS,
  PRESENTATION_ENGLISH_OPTIONS,
  RECOMMENDATION_OPTIONS,
  REJECT_REASON_OPTIONS,
  TECHNICAL_DEPTH_OPTIONS,
  TOPIC_CONFORMITY_OPTIONS,
  TOPIC_COVERAGE_OPTIONS,
  labelOf
} from '../utils/reviewOptions'

const REVIEW_FIELDS = [
  { key: 'topicConformity', label: '主题匹配度', options: TOPIC_CONFORMITY_OPTIONS },
  { key: 'topicCoverage', label: '主题覆盖度', options: TOPIC_COVERAGE_OPTIONS },
  { key: 'innovation', label: '创新性', options: INNOVATION_OPTIONS },
  { key: 'integrality', label: '完整性', options: INTEGRALITY_OPTIONS },
  { key: 'literaryPresentation', label: '文字表达', options: LITERARY_OPTIONS },
  { key: 'technicalDepth', label: '技术深度', options: TECHNICAL_DEPTH_OPTIONS },
  { key: 'presentationEnglish', label: '表达与英文', options: PRESENTATION_ENGLISH_OPTIONS },
  { key: 'overallOrganization', label: '整体组织', options: OVERALL_ORGANIZATION_OPTIONS }
]

const route = useRoute()
const router = useRouter()
const detail = ref(null)
const loading = ref(false)
const deciding = ref(false)
const decisionForm = reactive({ decision: '', comment: '' })

const paper = computed(() => detail.value?.paper || {})
const mainFile = computed(() =>
  (paper.value.files || []).find((file) => file.fileType === 'MAIN') || null
)
const supplements = computed(() =>
  (paper.value.files || []).filter((file) => file.fileType === 'SUPPLEMENT')
)

async function load() {
  const id = Number(route.params.id)
  if (!Number.isFinite(id) || id <= 0) {
    router.replace('/admin/papers')
    return
  }
  loading.value = true
  try {
    const res = await getAdminPaper(id)
    detail.value = res.data
  } catch (error) {
    if (error?.response?.status === 404) {
      router.replace('/admin/papers')
    }
  } finally {
    loading.value = false
  }
}

function extensionOf(name) {
  const value = name || ''
  const dot = value.lastIndexOf('.')
  return dot < 0 ? '' : value.slice(dot + 1).toLowerCase()
}

function canPreview(file) {
  return ['pdf', 'jpg', 'jpeg', 'png'].includes(extensionOf(file.originalName))
}

function previewFile(file) {
  if (!canPreview(file)) {
    ElMessage.info('该格式暂不支持在线预览，请下载查看')
    return
  }
  window.open(adminPaperFileUrl(paper.value.id, file.id), '_blank')
}

function downloadFile(file) {
  window.open(adminPaperFileUrl(paper.value.id, file.id, true), '_blank')
}

function downloadFinal() {
  window.open(adminFinalFileUrl(paper.value.id), '_blank')
}

function rejectReasons(review) {
  return REJECT_REASON_OPTIONS
    .filter((reason) => review[reason.value])
    .map((reason) => reason.label)
}

function recommendationLabel(value) {
  return labelOf(RECOMMENDATION_OPTIONS, value)
}

function recommendationType(value) {
  if (!value) return 'info'
  return value.includes('ACCEPT') ? 'success' : 'danger'
}

async function submitDecision() {
  if (!decisionForm.decision) {
    ElMessage.warning('请选择录用决定')
    return
  }
  if (decisionForm.decision === 'REJECTED' && !decisionForm.comment.trim()) {
    ElMessage.warning('未录用必须填写决定意见')
    return
  }
  try {
    await ElMessageBox.confirm('决定提交后不可修改，确定吗？', '提交决定', {
      type: 'warning',
      confirmButtonText: '提交',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }

  deciding.value = true
  try {
    await decideAdminPaper(paper.value.id, {
      decision: decisionForm.decision,
      comment: decisionForm.comment.trim()
    })
    ElMessage.success('决定已提交')
    decisionForm.decision = ''
    decisionForm.comment = ''
    await load()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    deciding.value = false
  }
}

async function requestRevision() {
  let comment = ''
  try {
    const result = await ElMessageBox.prompt(
      '可选：填写修改说明，将随通知发送给作者',
      '要求作者修改',
      {
        confirmButtonText: '发送修改请求',
        cancelButtonText: '取消',
        inputType: 'textarea'
      }
    )
    comment = result.value || ''
  } catch {
    return
  }
  try {
    await requestPaperRevision(paper.value.id, comment.trim())
    ElMessage.success('已通知作者修改')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

function statusType(code) {
  if (code === 'DRAFT') return 'warning'
  if (code === 'SUBMITTED') return 'primary'
  if (code === 'UNDER_REVIEW') return 'warning'
  if (code === 'REVISION_REQUESTED') return 'warning'
  if (code === 'REVIEW_RETURNED') return 'info'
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

onMounted(load)
</script>

<style scoped>
.admin-detail-page {
  max-width: 1200px;
}
.head-actions {
  display: flex;
  gap: 8px;
}
.revision-alert {
  margin-top: 12px;
}
.summary {
  margin: 16px 0 8px;
}
.section {
  margin-top: 24px;
}
.section h3 {
  font-size: 16px;
  margin: 0 0 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}
.section h4 {
  font-size: 14px;
  margin: 16px 0 8px;
}
.section-label {
  color: #606266;
  font-size: 13px;
}
.abstract-block {
  margin-bottom: 12px;
}
.abstract-block p {
  margin: 4px 0 0;
}
.pre-wrap {
  white-space: pre-wrap;
  line-height: 1.7;
}
.author-item {
  padding: 8px 0;
  border-bottom: 1px dashed #ebeef5;
}
.author-line {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.affiliations {
  margin-top: 4px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.affiliation {
  color: #606266;
  font-size: 13px;
}
.muted {
  color: #909399;
  font-size: 12px;
  margin-left: 6px;
}
.keywords {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.file-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 8px 0;
  border-bottom: 1px dashed #ebeef5;
}
.final-file {
  margin-top: 12px;
}
.review-card {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 14px 16px;
  margin-bottom: 14px;
  background: #fafafa;
}
.review-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
}
.rating-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px 20px;
  margin-bottom: 12px;
}
.rating-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 13px;
}
.review-text {
  margin: 12px 0;
}
.review-text h4 {
  margin: 0 0 6px;
}
.reason-tag {
  margin: 0 8px 8px 0;
}
</style>
