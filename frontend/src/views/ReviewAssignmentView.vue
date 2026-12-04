<template>
  <div v-loading="loading" class="page-card assignment-page">
    <template v-if="assignment">
      <div class="page-head">
        <div>
          <h2>{{ paper.titleZh || paper.titleEn || '未填写标题' }}</h2>
          <p class="sub">
            编号 {{ paper.paperNo }} · {{ paper.typeName }} ·
            <el-tag :type="paperStatusType(paper.status)" size="small">
              {{ paper.statusName || paper.status }}
            </el-tag>
            <el-tag :type="assignmentStatusType(assignment.assignmentStatus)" size="small">
              {{ assignmentStatusLabel(assignment.assignmentStatus) }}
            </el-tag>
          </p>
        </div>
        <el-button @click="router.push('/reviewer/workbench')">返回工作台</el-button>
      </div>

      <el-descriptions :column="2" border class="summary">
        <el-descriptions-item label="评审轮次">第 {{ assignment.roundNo }} 轮</el-descriptions-item>
        <el-descriptions-item label="分配时间">
          {{ formatDateTime(assignment.assignedAt) }}
        </el-descriptions-item>
        <el-descriptions-item label="论文提交时间">
          {{ formatDateTime(paper.submittedAt) }}
        </el-descriptions-item>
        <el-descriptions-item label="任务状态">
          {{ assignmentStatusLabel(assignment.assignmentStatus) }}
        </el-descriptions-item>
      </el-descriptions>

      <section class="section">
        <h3>论文信息</h3>
        <div class="abstract-block">
          <div class="section-label">英文标题</div>
          <p>{{ paper.titleEn || '未填写' }}</p>
        </div>
        <div class="abstract-block">
          <div class="section-label">中文摘要</div>
          <p class="pre-wrap">{{ paper.abstractZh || '未填写' }}</p>
        </div>
        <div class="abstract-block">
          <div class="section-label">英文摘要</div>
          <p class="pre-wrap">{{ paper.abstractEn || '未填写' }}</p>
        </div>

        <h4>作者</h4>
        <el-empty
          v-if="paper.authors.length === 0"
          description="没有作者信息"
          :image-size="50"
        />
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
        <el-alert
          v-if="!mainFile"
          type="warning"
          :closable="false"
          show-icon
          title="尚未上传正文主文件"
        />
        <div v-else class="file-row">
          <div>
            <strong>{{ mainFile.originalName }}</strong>
            <span class="muted">
              {{ formatFileSize(mainFile.sizeBytes) }} ·
              {{ formatDateTime(mainFile.uploadedAt) }}
            </span>
          </div>
          <div>
            <el-button v-if="canPreview(mainFile)" link type="primary" @click="previewFile(mainFile)">
              预览
            </el-button>
            <el-button link @click="downloadFile(mainFile)">下载</el-button>
          </div>
        </div>
        <div v-for="file in supplements" :key="file.id" class="file-row">
          <div>
            <span>{{ file.originalName }}</span>
            <span class="muted">
              {{ formatFileSize(file.sizeBytes) }} ·
              {{ formatDateTime(file.uploadedAt) }}
            </span>
          </div>
          <div>
            <el-button v-if="canPreview(file)" link type="primary" @click="previewFile(file)">
              预览
            </el-button>
            <el-button link @click="downloadFile(file)">下载</el-button>
          </div>
        </div>
      </section>

      <section class="section">
        <h3>评审表</h3>

        <template v-if="review">
          <el-descriptions :column="2" border class="review-summary">
            <el-descriptions-item
              v-for="field in reviewFields"
              :key="field.label"
              :label="field.label"
            >
              {{ field.value }}
            </el-descriptions-item>
          </el-descriptions>
          <div class="review-text">
            <h4>总体意见</h4>
            <p class="pre-wrap">{{ review.comments || '未填写' }}</p>
          </div>
          <div v-if="reviewRejectReasons.length > 0" class="review-text">
            <h4>拒稿原因</h4>
            <el-tag v-for="reason in reviewRejectReasons" :key="reason" type="danger" class="reason-tag">
              {{ reason }}
            </el-tag>
          </div>
          <div v-if="review.detailedComments" class="review-text">
            <h4>详细意见</h4>
            <p class="pre-wrap">{{ review.detailedComments }}</p>
          </div>
          <el-alert
            type="success"
            :closable="false"
            show-icon
            title="评审已提交，内容只读"
          />
        </template>

        <el-form v-else label-position="top">
          <div class="rating-grid">
            <div v-for="field in ratingFields" :key="field.key" class="rating-item">
              <div class="section-label">{{ field.label }}</div>
              <el-radio-group v-model="form[field.key]">
                <el-radio
                  v-for="option in field.options"
                  :key="option.value"
                  :label="option.value"
                >
                  {{ option.label }}
                </el-radio>
              </el-radio-group>
            </div>
          </div>

          <el-divider />

          <div class="section-label">录用建议</div>
          <el-radio-group v-model="form.recommendation" class="recommendation">
            <el-radio
              v-for="option in RECOMMENDATION_OPTIONS"
              :key="option.value"
              :label="option.value"
            >
              {{ option.label }}
            </el-radio>
          </el-radio-group>

          <template v-if="isRejectRecommendation(form.recommendation)">
            <div class="section-label">拒稿原因（至少选择一个）</div>
            <div class="reasons">
              <el-checkbox
                v-for="reason in REJECT_REASON_OPTIONS"
                :key="reason.value"
                v-model="form[reason.value]"
              >
                {{ reason.label }}
              </el-checkbox>
            </div>
            <el-form-item label="详细拒稿意见" required>
              <el-input
                v-model="form.detailedComments"
                type="textarea"
                :rows="4"
                placeholder="请说明需要大改/拒稿的具体问题"
              />
            </el-form-item>
          </template>

          <el-form-item label="总体意见" required>
            <el-input
              v-model="form.comments"
              type="textarea"
              :rows="4"
              placeholder="请填写总体评价和建议"
            />
          </el-form-item>

          <div class="actions">
            <el-button type="primary" :loading="submitting" @click="submit">
              提交评审
            </el-button>
            <el-button @click="router.push('/reviewer/workbench')">返回工作台</el-button>
          </div>
        </el-form>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getReviewAssignment, submitReview } from '../api/review'
import { paperFileUrl } from '../api/paper'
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
  isRejectRecommendation,
  labelOf
} from '../utils/reviewOptions'

const route = useRoute()
const router = useRouter()
const assignment = ref(null)
const loading = ref(false)
const submitting = ref(false)

const form = reactive({
  topicConformity: '',
  topicCoverage: '',
  innovation: '',
  integrality: '',
  literaryPresentation: '',
  technicalDepth: '',
  presentationEnglish: '',
  overallOrganization: '',
  recommendation: '',
  comments: '',
  detailQuality: false,
  detailMajorRewrite: false,
  detailWrongTopic: false,
  detailedComments: ''
})

const ratingFields = [
  { key: 'topicConformity', label: '主题匹配度', options: TOPIC_CONFORMITY_OPTIONS },
  { key: 'topicCoverage', label: '主题覆盖度', options: TOPIC_COVERAGE_OPTIONS },
  { key: 'innovation', label: '创新性', options: INNOVATION_OPTIONS },
  { key: 'integrality', label: '完整性', options: INTEGRALITY_OPTIONS },
  { key: 'literaryPresentation', label: '文字表达', options: LITERARY_OPTIONS },
  { key: 'technicalDepth', label: '技术深度', options: TECHNICAL_DEPTH_OPTIONS },
  { key: 'presentationEnglish', label: '表达与英文', options: PRESENTATION_ENGLISH_OPTIONS },
  { key: 'overallOrganization', label: '整体组织', options: OVERALL_ORGANIZATION_OPTIONS }
]

const paper = computed(() => assignment.value?.paper || {})
const review = computed(() => assignment.value?.review || null)
const mainFile = computed(() =>
  (paper.value.files || []).find((file) => file.fileType === 'MAIN') || null
)
const supplements = computed(() =>
  (paper.value.files || []).filter((file) => file.fileType === 'SUPPLEMENT')
)

const reviewFields = computed(() => {
  if (!review.value) {
    return []
  }
  return [
    { label: '主题匹配度', value: labelOf(TOPIC_CONFORMITY_OPTIONS, review.value.topicConformity) },
    { label: '主题覆盖度', value: labelOf(TOPIC_COVERAGE_OPTIONS, review.value.topicCoverage) },
    { label: '创新性', value: labelOf(INNOVATION_OPTIONS, review.value.innovation) },
    { label: '完整性', value: labelOf(INTEGRALITY_OPTIONS, review.value.integrality) },
    { label: '文字表达', value: labelOf(LITERARY_OPTIONS, review.value.literaryPresentation) },
    { label: '技术深度', value: labelOf(TECHNICAL_DEPTH_OPTIONS, review.value.technicalDepth) },
    { label: '表达与英文', value: labelOf(PRESENTATION_ENGLISH_OPTIONS, review.value.presentationEnglish) },
    { label: '整体组织', value: labelOf(OVERALL_ORGANIZATION_OPTIONS, review.value.overallOrganization) },
    { label: '录用建议', value: labelOf(RECOMMENDATION_OPTIONS, review.value.recommendation) }
  ]
})

const reviewRejectReasons = computed(() => {
  if (!review.value) {
    return []
  }
  return REJECT_REASON_OPTIONS
    .filter((reason) => review.value[reason.value])
    .map((reason) => reason.label)
})

async function load() {
  const id = Number(route.params.id)
  if (!Number.isFinite(id) || id <= 0) {
    router.replace('/reviewer/workbench')
    return
  }
  loading.value = true
  try {
    const res = await getReviewAssignment(id)
    assignment.value = res.data
    fillForm(res.data.review)
  } catch (error) {
    if (error?.response?.status === 403 || error?.response?.status === 404) {
      router.replace('/reviewer/workbench')
    }
  } finally {
    loading.value = false
  }
}

function fillForm(data) {
  if (!data) {
    return
  }
  form.topicConformity = data.topicConformity || ''
  form.topicCoverage = data.topicCoverage || ''
  form.innovation = data.innovation || ''
  form.integrality = data.integrality || ''
  form.literaryPresentation = data.literaryPresentation || ''
  form.technicalDepth = data.technicalDepth || ''
  form.presentationEnglish = data.presentationEnglish || ''
  form.overallOrganization = data.overallOrganization || ''
  form.recommendation = data.recommendation || ''
  form.comments = data.comments || ''
  form.detailQuality = Boolean(data.detailQuality)
  form.detailMajorRewrite = Boolean(data.detailMajorRewrite)
  form.detailWrongTopic = Boolean(data.detailWrongTopic)
  form.detailedComments = data.detailedComments || ''
}

function validate() {
  const missing = ratingFields.find((field) => !form[field.key])
  if (missing) {
    ElMessage.warning(`请完成：${missing.label}`)
    return false
  }
  if (!form.recommendation) {
    ElMessage.warning('请选择录用建议')
    return false
  }
  if (!form.comments.trim()) {
    ElMessage.warning('请填写总体意见')
    return false
  }
  if (isRejectRecommendation(form.recommendation)) {
    if (!form.detailQuality && !form.detailMajorRewrite && !form.detailWrongTopic) {
      ElMessage.warning('拒稿必须至少选择一个拒稿原因')
      return false
    }
    if (!form.detailedComments.trim()) {
      ElMessage.warning('拒稿必须填写详细意见')
      return false
    }
  }
  return true
}

async function submit() {
  if (!validate()) {
    return
  }
  try {
    await ElMessageBox.confirm('提交后评审只读，确定提交吗？', '提交评审', {
      type: 'warning',
      confirmButtonText: '提交',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }

  const reject = isRejectRecommendation(form.recommendation)
  const payload = {
    ...form,
    comments: form.comments.trim(),
    detailQuality: reject ? form.detailQuality : false,
    detailMajorRewrite: reject ? form.detailMajorRewrite : false,
    detailWrongTopic: reject ? form.detailWrongTopic : false,
    detailedComments: reject ? form.detailedComments.trim() : null
  }

  submitting.value = true
  try {
    await submitReview(assignment.value.assignmentId, payload)
    ElMessage.success('评审已提交')
    await load()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    submitting.value = false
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
  window.open(paperFileUrl(paper.value.id, file.id), '_blank')
}

function downloadFile(file) {
  window.open(paperFileUrl(paper.value.id, file.id, true), '_blank')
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
.assignment-page {
  max-width: 1100px;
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
  margin: 18px 0 8px;
}
.section-label {
  color: #606266;
  font-size: 13px;
  margin-bottom: 6px;
}
.abstract-block {
  margin-bottom: 12px;
}
.abstract-block p {
  margin: 0;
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
.rating-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px 24px;
}
.rating-item {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px;
}
.rating-item :deep(.el-radio-group) {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.recommendation {
  margin-bottom: 16px;
}
.reasons {
  margin-bottom: 12px;
}
.review-summary {
  margin-bottom: 16px;
}
.review-text {
  margin: 14px 0;
}
.review-text h4 {
  margin: 0 0 6px;
}
.reason-tag {
  margin: 0 8px 8px 0;
}
.actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}
</style>
