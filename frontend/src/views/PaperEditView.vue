<template>
  <div class="page-card paper-edit-page">
    <div class="page-head">
      <div>
        <h2>{{ isNew ? '新建论文' : '编辑论文' }}</h2>
        <p class="sub">
          <template v-if="paper">
            编号 {{ paper.paperNo }} · {{ paper.statusName || paper.status }}
          </template>
          <template v-else>
            保存后生成论文编号；草稿可以暂不填写标题和摘要。
          </template>
        </p>
      </div>
      <el-button @click="router.push('/papers')">返回列表</el-button>
    </div>

    <el-form
      ref="formRef"
      v-loading="loading"
      :model="form"
      :rules="rules"
      label-width="110px"
      class="paper-form"
    >
      <el-form-item label="论文类型" prop="typeCode">
        <el-select v-model="form.typeCode" placeholder="请选择论文类型" style="width: 280px">
          <el-option
            v-for="type in paperTypes"
            :key="type.code"
            :label="type.nameZh"
            :value="type.code"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="中文标题" prop="titleZh">
        <el-input v-model="form.titleZh" maxlength="500" show-word-limit />
      </el-form-item>
      <el-form-item label="英文标题" prop="titleEn">
        <el-input v-model="form.titleEn" maxlength="500" show-word-limit />
      </el-form-item>
      <el-form-item label="中文摘要" prop="abstractZh">
        <el-input v-model="form.abstractZh" type="textarea" :rows="5" />
      </el-form-item>
      <el-form-item label="英文摘要" prop="abstractEn">
        <el-input v-model="form.abstractEn" type="textarea" :rows="5" />
      </el-form-item>

      <el-divider content-position="left">关键词</el-divider>
      <KeywordEditor v-model="form.keywords" />

      <el-divider content-position="left">作者</el-divider>
      <AuthorEditor v-model="form.authors" />

      <el-divider content-position="left">文件</el-divider>
      <PaperFileUploader
        :paper-id="paperId"
        :status="paper?.status || 'DRAFT'"
        :files="paper?.files || []"
        :ensure-draft="ensureDraft"
        @changed="handleFilesChanged"
      />

      <el-card shadow="never" class="checklist">
        <template #header>提交检查</template>
        <div v-for="item in completionItems" :key="item.label" class="check-item">
          <span :class="['dot', item.done ? 'done' : 'todo']">
            {{ item.done ? '✓' : '○' }}
          </span>
          <span>{{ item.label }}</span>
        </div>
      </el-card>

      <div class="actions">
        <el-button
          type="primary"
          :loading="saving || submitting"
          :disabled="loading"
          @click="save()"
        >
          保存草稿
        </el-button>
        <el-button
          :loading="submitting"
          :disabled="!paperId || loading || saving || !submitReady"
          @click="submit"
        >
          提交送审
        </el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  createPaper,
  getPaper,
  listPaperTypes,
  submitPaper,
  updatePaper
} from '../api/paper'
import KeywordEditor from '../components/KeywordEditor.vue'
import AuthorEditor from '../components/AuthorEditor.vue'
import PaperFileUploader from '../components/PaperFileUploader.vue'

const route = useRoute()
const router = useRouter()

const isNew = computed(() => route.name === 'paper-new')
const formRef = ref()
const paperTypes = ref([])
const paper = ref(null)
const paperId = ref(null)
const loading = ref(false)
const saving = ref(false)
const submitting = ref(false)

const form = reactive(emptyForm())

const rules = {
  typeCode: [{ required: true, message: '请选择论文类型', trigger: 'change' }]
}

// 提交检查清单：与后端 Service 预检、数据库触发器规则保持一致
const completionItems = computed(() => {
  const authorResult = validateAuthors(form.authors)
  const authors = authorResult.authors || []
  const authorsValid = authors.length > 0 && !authorResult.error
  return [
    { label: '论文类型', done: Boolean(form.typeCode) },
    {
      label: '中英文标题',
      done: Boolean((form.titleZh || '').trim() && (form.titleEn || '').trim())
    },
    {
      label: '中英文摘要',
      done: Boolean((form.abstractZh || '').trim() && (form.abstractEn || '').trim())
    },
    {
      label: '3–5 个关键词，且每个关键词中英文都填写',
      done: hasCompleteKeywords(form.keywords)
    },
    { label: '至少 1 位作者（姓名和单位完整）', done: authorsValid },
    {
      label: '至少 1 位通讯作者',
      done: authorsValid && authors.some((author) => author.corresponding)
    },
    {
      label: '正文主文件',
      done: (paper.value?.files || []).some((file) => file.fileType === 'MAIN')
    }
  ]
})
const submitReady = computed(() => completionItems.value.every((item) => item.done))

// 与后端 PaperService.buildKeywords 保持一致：trim + 中英文小写组合去重
function normalizeKeywords(rows) {
  const unique = new Map()
  for (const keyword of rows || []) {
    const keywordZh = (keyword.keywordZh || '').trim()
    const keywordEn = (keyword.keywordEn || '').trim()
    if (!keywordZh && !keywordEn) {
      continue
    }
    const key = `${keywordZh.toLowerCase()} ${keywordEn.toLowerCase()}`
    if (!unique.has(key)) {
      unique.set(key, { keywordZh, keywordEn })
    }
  }
  return Array.from(unique.values())
}

function hasCompleteKeywords(rows) {
  const keywords = normalizeKeywords(rows)
  return keywords.length >= 3 && keywords.length <= 5 &&
    keywords.every((keyword) => keyword.keywordZh && keyword.keywordEn)
}

function normalizeAffiliations(rows) {
  return (rows || [])
    .map((affiliation) => ({
      affiliationName: (affiliation.affiliationName || '').trim(),
      postalCode: (affiliation.postalCode || '').trim()
    }))
    .filter((affiliation) => affiliation.affiliationName || affiliation.postalCode)
}

// 完全空白的作者行会被剔除；部分填写的行保留下来，由 validateAuthors 报错
function normalizeAuthors(rows) {
  return (rows || [])
    .map((author) => ({
      name: (author.name || '').trim(),
      namePinyin: (author.namePinyin || '').trim(),
      email: (author.email || '').trim(),
      coFirst: Boolean(author.coFirst),
      corresponding: Boolean(author.corresponding),
      correspondingOrder: author.corresponding ? author.correspondingOrder : null,
      affiliations: normalizeAffiliations(author.affiliations)
    }))
    .filter((author) =>
      author.name || author.namePinyin || author.email || author.coFirst ||
      author.corresponding || author.affiliations.length > 0
    )
}

function validateAuthors(rows) {
  const authors = normalizeAuthors(rows)
  const emails = new Set()
  const orders = new Set()
  for (const author of authors) {
    if (!author.name) {
      return { error: '作者姓名不能为空' }
    }
    if (author.affiliations.length === 0) {
      return { error: `作者「${author.name}」至少需要一个署名单位` }
    }
    if (author.affiliations.some((affiliation) => !affiliation.affiliationName)) {
      return { error: `作者「${author.name}」的署名单位名称不能为空` }
    }
    if (author.corresponding) {
      if (!author.email || !author.email.includes('@')) {
        return { error: `通讯作者「${author.name}」必须填写有效邮箱` }
      }
      if (!author.correspondingOrder || author.correspondingOrder < 1) {
        return { error: `通讯作者「${author.name}」必须填写通讯次序` }
      }
      const emailKey = author.email.toLowerCase()
      if (emails.has(emailKey)) {
        return { error: '不同通讯作者的邮箱不能重复' }
      }
      emails.add(emailKey)
      if (orders.has(author.correspondingOrder)) {
        return { error: '通讯作者次序不能重复' }
      }
      orders.add(author.correspondingOrder)
    }
  }
  return { authors }
}

function emptyForm() {
  return {
    typeCode: '',
    titleZh: '',
    titleEn: '',
    abstractZh: '',
    abstractEn: '',
    authors: [],
    keywords: []
  }
}

async function loadPaperTypes() {
  try {
    const res = await listPaperTypes()
    paperTypes.value = res.data || []
    if (!form.typeCode && paperTypes.value.length > 0) {
      form.typeCode = paperTypes.value[0].code
    }
  } catch {
    // 全局拦截器已提示错误
  }
}

async function loadPaper() {
  const id = Number(route.params.id)
  if (!Number.isFinite(id) || id <= 0) {
    ElMessage.error('论文编号不正确')
    router.replace('/papers')
    return
  }

  loading.value = true
  try {
    const res = await getPaper(id)
    const data = res.data
    if (data.status !== 'DRAFT') {
      ElMessage.warning('已提交的论文不能修改')
      router.replace(`/papers/${id}`)
      return
    }

    paper.value = data
    paperId.value = data.id
    form.typeCode = data.typeCode ?? ''
    form.titleZh = data.titleZh ?? ''
    form.titleEn = data.titleEn ?? ''
    form.abstractZh = data.abstractZh ?? ''
    form.abstractEn = data.abstractEn ?? ''
    form.authors = (data.authors || []).map((author) => ({
      name: author.name ?? '',
      namePinyin: author.namePinyin ?? '',
      email: author.email ?? '',
      coFirst: Boolean(author.coFirst),
      corresponding: Boolean(author.corresponding),
      correspondingOrder: author.correspondingOrder ?? null,
      affiliations: (author.affiliations || []).map((affiliation) => ({
        affiliationName: affiliation.affiliationName ?? '',
        postalCode: affiliation.postalCode ?? ''
      }))
    }))
    form.keywords = (data.keywords || []).map((keyword) => ({
      keywordZh: keyword.keywordZh ?? '',
      keywordEn: keyword.keywordEn ?? ''
    }))
  } catch (error) {
    if (error?.response?.status === 404) {
      router.replace('/papers')
    }
  } finally {
    loading.value = false
  }
}

function buildPayload(authors) {
  return {
    typeCode: form.typeCode,
    titleZh: form.titleZh,
    titleEn: form.titleEn,
    abstractZh: form.abstractZh,
    abstractEn: form.abstractEn,
    authors,
    // 空白行过滤、trim、去重；与后端 buildKeywords 规则一致
    keywords: normalizeKeywords(form.keywords)
  }
}

/**
 * 保存当前表单（新建或更新），返回 paperId；失败返回 null。
 * navigate=true 时，新建成功会切到编辑 URL。
 */
async function persistDraft({ showMessage = true, navigate = true } = {}) {
  try {
    await formRef.value.validate()
  } catch {
    return null
  }

  const authorResult = validateAuthors(form.authors)
  if (authorResult.error) {
    ElMessage.warning(authorResult.error)
    return null
  }

  saving.value = true
  try {
    const payload = buildPayload(authorResult.authors)
    const res = paperId.value
      ? await updatePaper(paperId.value, payload)
      : await createPaper(payload)

    paper.value = res.data
    paperId.value = res.data.id
    if (showMessage) {
      ElMessage.success('草稿已保存')
    }

    if (navigate && isNew.value) {
      // 首次保存后切到编辑 URL，刷新/上传时复用同一个 paperId
      await router.replace(`/papers/${paperId.value}/edit`)
    }
    return paperId.value
  } catch {
    // 全局拦截器已提示错误
    return null
  } finally {
    saving.value = false
  }
}

async function save(showMessage = true) {
  return Boolean(await persistDraft({ showMessage, navigate: true }))
}

// 文件上传前调用：先保存表单（新建则创建草稿），返回 paperId
async function ensureDraft() {
  const id = await persistDraft({ showMessage: false, navigate: false })
  if (!id) {
    throw new Error('草稿保存失败')
  }
  return id
}

// 文件上传/删除后刷新：新建页切到编辑 URL，编辑页重新加载详情
async function handleFilesChanged() {
  if (!paperId.value) {
    return
  }
  if (isNew.value) {
    await router.replace(`/papers/${paperId.value}/edit`)
  } else {
    await loadPaper()
  }
}

async function submit() {
  if (!paperId.value) {
    return
  }
  if (!submitReady.value) {
    ElMessage.warning('请先完成提交检查清单')
    return
  }
  const id = await persistDraft({ showMessage: false, navigate: false })
  if (!id) {
    return
  }

  submitting.value = true
  try {
    await submitPaper(id)
    ElMessage.success('已提交送审')
    router.push(`/papers/${id}`)
  } catch {
    // 全局拦截器已提示错误
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await loadPaperTypes()
  if (!isNew.value) {
    await loadPaper()
  }
})
</script>

<style scoped>
.paper-edit-page {
  max-width: 960px;
}
.paper-form {
  margin-top: 8px;
}
.summary {
  margin-bottom: 16px;
}
.hint {
  margin-bottom: 20px;
}
.checklist {
  margin: 8px 0 20px;
}
.check-item {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 6px 0;
  color: #606266;
}
.dot {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
}
.dot.done {
  background: #f0f9eb;
  color: #67c23a;
}
.dot.todo {
  background: #fdf6ec;
  color: #e6a23c;
}
.actions {
  display: flex;
  gap: 12px;
}
</style>
