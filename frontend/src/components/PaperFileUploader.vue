<template>
  <div class="file-uploader">
    <div class="section-head">
      <h3>正文主文件</h3>
      <span class="hint">PDF / DOC / DOCX，单个不超过 10MB</span>
    </div>

    <div v-if="mainFile" class="file-row">
      <div class="file-info">
        <div class="file-name">{{ mainFile.originalName }}</div>
        <div class="file-meta">
          {{ formatFileSize(mainFile.sizeBytes) }} · {{ formatDateTime(mainFile.uploadedAt) }}
        </div>
      </div>
      <div class="file-actions">
        <el-button link type="primary" @click="preview(mainFile)">预览</el-button>
        <el-button link @click="download(mainFile)">下载</el-button>
        <el-button v-if="canEdit" link type="primary" :disabled="uploading" @click="triggerMain">
          替换
        </el-button>
        <el-button
          v-if="canEdit"
          link
          type="danger"
          :disabled="uploading"
          @click="removeFile(mainFile)"
        >
          删除
        </el-button>
      </div>
    </div>
    <el-button
      v-else
      type="primary"
      plain
      :disabled="!canEdit || uploading"
      @click="triggerMain"
    >
      上传正文
    </el-button>

    <input
      ref="mainInput"
      type="file"
      accept=".pdf,.doc,.docx"
      hidden
      @change="onMainSelected"
    />

    <div v-if="uploading" class="progress">
      <el-progress :percentage="progress" />
      <span class="progress-name">{{ uploadingName }}</span>
    </div>

    <el-divider />

    <div class="section-head">
      <h3>补充文件</h3>
      <span class="hint">PDF / DOC / DOCX / JPG / PNG，单个不超过 10MB，可多个</span>
    </div>

    <el-button
      type="primary"
      plain
      :disabled="!canEdit || uploading"
      @click="triggerSupplement"
    >
      上传补充文件
    </el-button>

    <input
      ref="supplementInput"
      type="file"
      accept=".pdf,.doc,.docx,.jpg,.jpeg,.png"
      multiple
      hidden
      @change="onSupplementsSelected"
    />

    <div v-for="file in supplements" :key="file.id" class="file-row">
      <div class="file-info">
        <div class="file-name">{{ file.originalName }}</div>
        <div class="file-meta">
          {{ formatFileSize(file.sizeBytes) }} · {{ formatDateTime(file.uploadedAt) }}
        </div>
      </div>
      <div class="file-actions">
        <el-button link type="primary" @click="preview(file)">预览</el-button>
        <el-button link @click="download(file)">下载</el-button>
        <el-button
          v-if="canEdit"
          link
          type="danger"
          :disabled="uploading"
          @click="removeFile(file)"
        >
          删除
        </el-button>
      </div>
    </div>

    <el-empty
      v-if="supplements.length === 0"
      description="没有补充文件"
      :image-size="50"
    />

    <el-alert
      v-if="!canEdit"
      type="info"
      :closable="false"
      show-icon
      title="已提交论文的文件只读"
    />
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deletePaperFile, paperFileUrl, uploadPaperFile } from '../api/paper'
import { formatDateTime, formatFileSize } from '../utils/format'

const props = defineProps({
  paperId: {
    type: Number,
    default: null
  },
  status: {
    type: String,
    default: 'DRAFT'
  },
  files: {
    type: Array,
    default: () => []
  },
  // 父组件提供：校验当前表单 → 创建/更新草稿 → 返回 paperId
  ensureDraft: {
    type: Function,
    required: true
  }
})
const emit = defineEmits(['changed'])

const mainInput = ref()
const supplementInput = ref()
const uploading = ref(false)
const progress = ref(0)
const uploadingName = ref('')

const canEdit = computed(() => props.status === 'DRAFT')
const mainFile = computed(() =>
  props.files.find((file) => file.fileType === 'MAIN') || null
)
const supplements = computed(() =>
  props.files.filter((file) => file.fileType === 'SUPPLEMENT')
)

const MAX_SIZE = 10 * 1024 * 1024

function extensionOf(name) {
  const value = name || ''
  const dot = value.lastIndexOf('.')
  return dot < 0 ? '' : value.slice(dot + 1).toLowerCase()
}

function validateFile(file, fileType) {
  if (!file) {
    return '请选择文件'
  }
  if (file.size > MAX_SIZE) {
    return '单个文件不能超过 10MB'
  }
  const extension = extensionOf(file.name)
  const allowed = fileType === 'MAIN'
    ? ['pdf', 'doc', 'docx']
    : ['pdf', 'doc', 'docx', 'jpg', 'jpeg', 'png']
  if (!allowed.includes(extension)) {
    return `不支持的文件类型：${extension || '未知'}`
  }
  return ''
}

function isPreviewable(file) {
  return ['pdf', 'jpg', 'jpeg', 'png'].includes(extensionOf(file.originalName))
}

function triggerMain() {
  if (!canEdit.value || uploading.value) {
    return
  }
  mainInput.value?.click()
}

function triggerSupplement() {
  if (!canEdit.value || uploading.value) {
    return
  }
  supplementInput.value?.click()
}

async function onMainSelected(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) {
    return
  }
  if (mainFile.value) {
    try {
      await ElMessageBox.confirm('上传新正文会替换当前正文，确定继续吗？', '替换正文', {
        type: 'warning',
        confirmButtonText: '替换',
        cancelButtonText: '取消'
      })
    } catch {
      return
    }
  }
  await uploadFiles([file], 'MAIN')
}

async function onSupplementsSelected(event) {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (files.length === 0) {
    return
  }
  await uploadFiles(files, 'SUPPLEMENT')
}

async function uploadFiles(files, fileType) {
  if (uploading.value) {
    return
  }
  if (!canEdit.value) {
    ElMessage.warning('只有草稿可以上传文件')
    return
  }
  for (const file of files) {
    const error = validateFile(file, fileType)
    if (error) {
      ElMessage.warning(error)
      return
    }
  }

  // 先置位，防止快速连续选文件时重复创建草稿
  uploading.value = true
  let paperId
  try {
    // 首次上传会先保存当前表单为草稿；已有草稿会先保存表单再上传
    paperId = await props.ensureDraft()
  } catch {
    uploading.value = false
    return
  }
  if (!paperId) {
    uploading.value = false
    return
  }

  let uploadedAny = false
  let failed = false
  try {
    for (const file of files) {
      uploadingName.value = file.name
      progress.value = 0
      try {
        await uploadPaperFile(paperId, file, fileType, (event) => {
          if (event.total) {
            progress.value = Math.round((event.loaded * 100) / event.total)
          }
        })
        uploadedAny = true
      } catch {
        // 全局拦截器已提示错误
        failed = true
        break
      }
    }
    if (uploadedAny && !failed) {
      ElMessage.success(fileType === 'MAIN' ? '正文已上传' : '补充文件已上传')
    }
  } finally {
    uploading.value = false
    progress.value = 0
    uploadingName.value = ''
    if (uploadedAny) {
      emit('changed')
    }
  }
}

async function removeFile(file) {
  if (uploading.value || !canEdit.value || !props.paperId) {
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除文件「${file.originalName}」吗？`, '删除文件', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deletePaperFile(props.paperId, file.id)
    ElMessage.success('文件已删除')
    emit('changed')
  } catch {
    // 全局拦截器已提示错误
  }
}

function preview(file) {
  if (!props.paperId) {
    return
  }
  if (!isPreviewable(file)) {
    ElMessage.info('该格式暂不支持在线预览，请下载查看')
    return
  }
  window.open(paperFileUrl(props.paperId, file.id), '_blank')
}

function download(file) {
  if (!props.paperId) {
    return
  }
  window.open(paperFileUrl(props.paperId, file.id, true), '_blank')
}
</script>

<style scoped>
.file-uploader {
  margin-bottom: 8px;
}
.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}
.section-head h3 {
  margin: 0 0 8px;
  font-size: 15px;
}
.hint {
  color: #909399;
  font-size: 12px;
}
.file-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 12px;
  margin: 8px 0;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  background: #fafafa;
}
.file-info {
  min-width: 0;
}
.file-name {
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.file-meta {
  color: #909399;
  font-size: 12px;
  margin-top: 2px;
}
.file-actions {
  display: flex;
  flex-shrink: 0;
}
.progress {
  margin-top: 10px;
}
.progress-name {
  color: #909399;
  font-size: 12px;
}
</style>
