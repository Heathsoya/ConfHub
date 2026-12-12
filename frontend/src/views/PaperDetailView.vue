<template>
  <div v-loading="loading" class="page-card detail-page">
    <template v-if="paper">
      <div class="page-head">
        <div>
          <h2>{{ paper.titleZh || paper.titleEn || '未填写标题' }}</h2>
          <p class="sub">
            编号 {{ paper.paperNo }} · {{ paper.typeName }} ·
            <el-tag :type="statusType(paper.status)" size="small">
              {{ paper.statusName || paper.status }}
            </el-tag>
          </p>
        </div>
        <div class="head-actions">
          <el-button v-if="isDraft" type="primary" @click="edit">编辑</el-button>
          <el-button v-if="isDraft" @click="submit">提交送审</el-button>
          <el-button v-if="isDraft" type="danger" @click="remove">删除</el-button>
          <template v-if="isRevision">
            <el-button
              type="primary"
              :loading="uploadingRevision"
              @click="triggerRevision"
            >
              替换正文
            </el-button>
            <el-button
              type="success"
              :loading="submittingRevision"
              @click="submitRevision"
            >
              提交修改稿
            </el-button>
            <input
              ref="revisionInput"
              type="file"
              accept=".pdf,.doc,.docx"
              hidden
              @change="onRevisionSelected"
            />
          </template>
          <el-button @click="router.push('/papers')">返回列表</el-button>
        </div>
      </div>

      <el-alert
        v-if="isRevision"
        type="warning"
        :closable="false"
        show-icon
        title="管理员要求修改：请替换正文后点击“提交修改稿”，提交后进入下一轮评审安排。"
        class="revision-alert"
      />

      <el-descriptions :column="2" border class="summary">
        <el-descriptions-item label="论文类型">{{ paper.typeName }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">
          {{ formatDateTime(paper.submittedAt) }}
        </el-descriptions-item>
        <el-descriptions-item label="英文标题" :span="2">
          {{ paper.titleEn || '未填写' }}
        </el-descriptions-item>
      </el-descriptions>

      <section class="section">
        <h3>摘要</h3>
        <div class="abstract-block">
          <div class="abstract-label">中文摘要</div>
          <p class="abstract-text">{{ paper.abstractZh || '未填写' }}</p>
        </div>
        <div class="abstract-block">
          <div class="abstract-label">英文摘要</div>
          <p class="abstract-text">{{ paper.abstractEn || '未填写' }}</p>
        </div>
      </section>

      <section class="section">
        <h3>作者</h3>
        <el-empty
          v-if="paper.authors.length === 0"
          description="还没有作者"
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
      </section>

      <section class="section">
        <h3>关键词</h3>
        <el-empty
          v-if="paper.keywords.length === 0"
          description="还没有关键词"
          :image-size="50"
        />
        <div class="keywords">
          <el-tag
            v-for="keyword in paper.keywords"
            :key="keyword.seqNo"
            class="keyword-tag"
          >
            {{ keyword.keywordZh || '' }}
            <span v-if="keyword.keywordZh && keyword.keywordEn"> / </span>
            {{ keyword.keywordEn || '' }}
            <span v-if="!keyword.keywordZh && !keyword.keywordEn">空关键词</span>
          </el-tag>
        </div>
      </section>

      <section class="section">
        <h3>文件</h3>
        <el-alert
          v-if="!mainFile"
          type="warning"
          :closable="false"
          show-icon
          title="尚未上传正文主文件"
        />
        <template v-else>
          <div class="file-head">
            <div>
              <strong>{{ mainFile.originalName }}</strong>
              <span class="muted">
                {{ formatFileSize(mainFile.sizeBytes) }} ·
                {{ formatDateTime(mainFile.uploadedAt) }}
              </span>
            </div>
            <div>
              <el-button link type="primary" @click="openInline(mainFile)">新窗口打开</el-button>
              <el-button link @click="download(mainFile)">下载正文</el-button>
            </div>
          </div>

          <iframe
            v-if="isPdf(mainFile.originalName)"
            :src="inlineUrl(mainFile)"
            class="pdf-frame"
            title="论文正文预览"
          />
          <img
            v-else-if="isImage(mainFile.originalName)"
            :src="inlineUrl(mainFile)"
            class="image-preview"
            alt="论文正文预览"
          />
          <el-alert
            v-else
            type="info"
            :closable="false"
            show-icon
            title="Word 文件暂不支持内嵌预览，请下载查看"
          />
        </template>

        <div v-if="supplements.length > 0" class="supplements">
          <h4>补充文件</h4>
          <div v-for="file in supplements" :key="file.id" class="file-row">
            <div>
              <span>{{ file.originalName }}</span>
              <span class="muted">
                {{ formatFileSize(file.sizeBytes) }} ·
                {{ formatDateTime(file.uploadedAt) }}
              </span>
            </div>
            <div>
              <el-button
                v-if="canPreview(file)"
                link
                type="primary"
                @click="openInline(file)"
              >
                预览
              </el-button>
              <el-button link @click="download(file)">下载</el-button>
            </div>
          </div>
        </div>

        <div class="final-section">
          <h4>作者定稿</h4>
          <div v-if="paper.finalFileName" class="file-row">
            <div>
              <strong>{{ paper.finalFileName }}</strong>
              <span class="muted">{{ formatDateTime(paper.finalSubmittedAt) }}</span>
            </div>
            <el-button link type="primary" @click="downloadFinal">下载定稿</el-button>
          </div>
          <template v-else-if="paper.status === 'ACCEPTED'">
            <el-alert
              type="success"
              :closable="false"
              show-icon
              title="论文已录用，请上传定稿（pdf/doc/docx，单个不超过 10MB）"
            />
            <el-button
              type="primary"
              class="upload-final"
              :loading="uploadingFinal"
              @click="triggerFinal"
            >
              上传定稿
            </el-button>
            <input
              ref="finalInput"
              type="file"
              accept=".pdf,.doc,.docx"
              hidden
              @change="onFinalSelected"
            />
          </template>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deletePaper,
  finalFileUrl,
  getPaper,
  paperFileUrl,
  submitPaper,
  uploadFinalFile,
  uploadPaperFile
} from '../api/paper'
import { formatDateTime, formatFileSize } from '../utils/format'

const route = useRoute()
const router = useRouter()
const paper = ref(null)
const loading = ref(false)
const finalInput = ref()
const uploadingFinal = ref(false)
const revisionInput = ref()
const uploadingRevision = ref(false)
const submittingRevision = ref(false)

const isDraft = computed(() => paper.value?.status === 'DRAFT')
const isRevision = computed(() => paper.value?.status === 'REVISION_REQUESTED')
const mainFile = computed(() =>
  (paper.value?.files || []).find((file) => file.fileType === 'MAIN') || null
)
const supplements = computed(() =>
  (paper.value?.files || []).filter((file) => file.fileType === 'SUPPLEMENT')
)

function statusType(code) {
  if (code === 'DRAFT') return 'warning'
  if (code === 'SUBMITTED') return 'primary'
  if (code === 'REVISION_REQUESTED') return 'warning'
  if (code === 'ACCEPTED') return 'success'
  if (code === 'REJECTED') return 'danger'
  return 'info'
}

function extensionOf(name) {
  const value = name || ''
  const dot = value.lastIndexOf('.')
  return dot < 0 ? '' : value.slice(dot + 1).toLowerCase()
}

function isPdf(name) {
  return extensionOf(name) === 'pdf'
}

function isImage(name) {
  return ['jpg', 'jpeg', 'png'].includes(extensionOf(name))
}

function canPreview(file) {
  return isPdf(file.originalName) || isImage(file.originalName)
}

function inlineUrl(file) {
  return paperFileUrl(paper.value.id, file.id)
}

function openInline(file) {
  if (!canPreview(file)) {
    ElMessage.info('该格式暂不支持在线预览，请下载查看')
    return
  }
  window.open(inlineUrl(file), '_blank')
}

function download(file) {
  window.open(paperFileUrl(paper.value.id, file.id, true), '_blank')
}

function downloadFinal() {
  window.open(finalFileUrl(paper.value.id), '_blank')
}

function triggerFinal() {
  if (uploadingFinal.value) {
    return
  }
  finalInput.value?.click()
}

async function onFinalSelected(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) {
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('定稿不能超过 10MB')
    return
  }
  const extension = extensionOf(file.name)
  if (!['pdf', 'doc', 'docx'].includes(extension)) {
    ElMessage.warning('定稿只支持 pdf/doc/docx')
    return
  }

  uploadingFinal.value = true
  try {
    await uploadFinalFile(paper.value.id, file)
    ElMessage.success('定稿已上传')
    await load()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    uploadingFinal.value = false
  }
}

function triggerRevision() {
  if (uploadingRevision.value) {
    return
  }
  revisionInput.value?.click()
}

async function onRevisionSelected(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) {
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('正文不能超过 10MB')
    return
  }
  const extension = extensionOf(file.name)
  if (!['pdf', 'doc', 'docx'].includes(extension)) {
    ElMessage.warning('正文只支持 pdf/doc/docx')
    return
  }

  uploadingRevision.value = true
  try {
    await uploadPaperFile(paper.value.id, file, 'MAIN')
    ElMessage.success('修改稿正文已替换')
    await load()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    uploadingRevision.value = false
  }
}

async function submitRevision() {
  try {
    await ElMessageBox.confirm(
      '提交后进入下一轮评审安排，正文不能再修改，确定提交吗？',
      '提交修改稿',
      { type: 'warning', confirmButtonText: '提交', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  submittingRevision.value = true
  try {
    await submitPaper(paper.value.id)
    ElMessage.success('修改稿已提交')
    await load()
  } catch {
    // 全局拦截器已提示错误
  } finally {
    submittingRevision.value = false
  }
}

async function load() {
  const id = Number(route.params.id)
  if (!Number.isFinite(id) || id <= 0) {
    ElMessage.error('论文编号不正确')
    router.replace('/papers')
    return
  }

  loading.value = true
  try {
    const res = await getPaper(id)
    paper.value = res.data
  } catch (error) {
    if (error?.response?.status === 404) {
      router.replace('/papers')
    }
  } finally {
    loading.value = false
  }
}

function edit() {
  router.push(`/papers/${paper.value.id}/edit`)
}

async function submit() {
  try {
    await ElMessageBox.confirm('提交后论文只读，确定送审吗？', '提交送审', {
      type: 'warning',
      confirmButtonText: '提交',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await submitPaper(paper.value.id)
    ElMessage.success('已提交送审')
    await load()
  } catch {
    // 全局拦截器已提示错误
  }
}

async function remove() {
  try {
    await ElMessageBox.confirm(
      `确定删除论文「${paper.value.paperNo}」吗？删除后不可恢复。`,
      '删除草稿',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    await deletePaper(paper.value.id)
    ElMessage.success('草稿已删除')
    router.push('/papers')
  } catch {
    // 全局拦截器已提示错误
  }
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<style scoped>
.detail-page {
  max-width: 1100px;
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
.abstract-block {
  margin-bottom: 14px;
}
.abstract-label {
  color: #909399;
  font-size: 13px;
  margin-bottom: 4px;
}
.abstract-text {
  margin: 0;
  white-space: pre-wrap;
  line-height: 1.7;
}
.author-item {
  padding: 10px 0;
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
.keyword-tag {
  margin: 0;
}
.file-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 10px;
}
.pdf-frame {
  width: 100%;
  height: 70vh;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
}
.image-preview {
  max-width: 100%;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
}
.final-section {
  margin-top: 20px;
}
.final-section h4 {
  margin: 0 0 8px;
  font-size: 14px;
}
.upload-final {
  margin-top: 10px;
}
.supplements {
  margin-top: 20px;
}
.supplements h4 {
  margin: 0 0 8px;
  font-size: 14px;
}
.file-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 8px 0;
  border-bottom: 1px dashed #ebeef5;
}
</style>
