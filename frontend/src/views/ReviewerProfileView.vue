<template>
  <div class="page-card">
    <div class="page-head">
      <div>
        <h2>评审资料</h2>
        <p class="sub">{{ profile.email }} · {{ profile.realName }}</p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>

    <el-descriptions :column="2" border class="summary">
      <el-descriptions-item label="可评审论文数">{{ profile.maxPapers }}</el-descriptions-item>
      <el-descriptions-item label="是否接单">
        <el-switch v-model="form.available" active-text="接单" inactive-text="暂停" />
      </el-descriptions-item>
    </el-descriptions>

    <div class="keyword-head">
      <h3>可评审关键词</h3>
      <el-button type="primary" plain size="small" @click="addKeyword">添加关键词</el-button>
    </div>
    <p class="sub">论文关键词与这里的关键词匹配后，才可能被自动分配给您。可评审论文数由管理员设置。</p>

    <div v-for="(keyword, index) in form.keywords" :key="index" class="keyword-row">
      <el-input v-model="keyword.keywordZh" placeholder="中文关键词" />
      <el-input v-model="keyword.keywordEn" placeholder="英文关键词" />
      <el-button type="danger" plain @click="removeKeyword(index)">删除</el-button>
    </div>
    <el-empty v-if="form.keywords.length === 0" description="还没有关键词，点击上方添加" />

    <el-button type="primary" :loading="saving" @click="save">保存评审资料</el-button>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getReviewerProfile, updateReviewerProfile } from '../api/reviewer'

const profile = reactive({
  userId: 0,
  email: '',
  realName: '',
  workUnit: '',
  maxPapers: 0
})
const form = reactive({
  available: true,
  keywords: []
})
const saving = ref(false)

function fill(data) {
  profile.userId = data.userId
  profile.email = data.email
  profile.realName = data.realName
  profile.workUnit = data.workUnit
  profile.maxPapers = data.maxPapers
  form.available = data.available
  form.keywords = (data.keywords || []).map((item) => ({
    keywordZh: item.keywordZh ?? '',
    keywordEn: item.keywordEn ?? ''
  }))
}

async function load() {
  try {
    const res = await getReviewerProfile()
    fill(res.data)
  } catch {
    // 全局拦截器已提示错误
  }
}

function addKeyword() {
  form.keywords.push({ keywordZh: '', keywordEn: '' })
}

function removeKeyword(index) {
  form.keywords.splice(index, 1)
}

async function save() {
  saving.value = true
  try {
    const res = await updateReviewerProfile({
      available: form.available,
      keywords: form.keywords
    })
    fill(res.data)
    ElMessage.success('评审资料已保存')
  } catch {
    // 全局拦截器已提示错误
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.summary {
  margin-bottom: 20px;
}
.keyword-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}
.keyword-head h3 {
  margin: 0;
  font-size: 16px;
}
.keyword-row {
  display: grid;
  grid-template-columns: 1fr 1fr auto;
  gap: 12px;
  margin-bottom: 10px;
}
</style>
