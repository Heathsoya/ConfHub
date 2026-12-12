<template>
  <div class="page-card">
    <div class="page-head">
      <div>
        <h2>评审专家导入</h2>
        <p class="sub">粘贴 JSON 数组，每个元素一个评审专家，逐行返回导入结果。</p>
      </div>
      <el-button @click="fillSample">填入示例</el-button>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="新邮箱会自动创建账号，初始密码在「模拟邮箱」中查看；已有邮箱会自动添加评审专家身份，使用原密码登录。"
    />

    <el-input
      v-model="jsonText"
      type="textarea"
      :rows="14"
      class="json-input"
      placeholder='[{"name":"张三","email":"reviewer1@example.com","gender":"MALE","workUnit":"XX大学ZZ学院","postalCode":"510000","photoPath":"https://example.com/photo.jpg","maxPapers":5,"keywords":[{"keywordZh":"数据库","keywordEn":"Database"}]}]'
    />

    <div class="actions">
      <el-button type="primary" :loading="importing" @click="submit">开始导入</el-button>
      <router-link to="/admin/mailbox">去模拟邮箱查看初始密码</router-link>
    </div>

    <el-table v-if="results.length" :data="results" border>
      <el-table-column prop="row" label="行" width="70" />
      <el-table-column prop="email" label="邮箱" min-width="220" />
      <el-table-column label="结果" width="100">
        <template #default="{ row }">
          <el-tag :type="row.success ? 'success' : 'danger'">
            {{ row.success ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="message" label="说明" min-width="280" />
    </el-table>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { importReviewers } from '../api/admin'

const jsonText = ref('')
const results = ref([])
const importing = ref(false)

const sample = [
  {
    name: '张三',
    email: 'reviewer1@example.com',
    gender: 'MALE',
    workUnit: 'XX大学ZZ学院',
    address: 'XX市XX路1号',
    postalCode: '510000',
    personalWebsite: '',
    bio: '研究方向：数据库系统',
    photoPath: 'https://example.com/photo.jpg',
    maxPapers: 5,
    keywords: [
      { keywordZh: '数据库', keywordEn: 'Database' },
      { keywordZh: '查询优化', keywordEn: 'Query Optimization' }
    ]
  }
]

function fillSample() {
  jsonText.value = JSON.stringify(sample, null, 2)
}

async function submit() {
  let items
  try {
    items = JSON.parse(jsonText.value)
  } catch {
    ElMessage.error('JSON 格式不正确')
    return
  }
  if (!Array.isArray(items) || items.length === 0) {
    ElMessage.error('请粘贴非空 JSON 数组')
    return
  }

  importing.value = true
  try {
    const res = await importReviewers(items)
    results.value = res.data
    const successCount = results.value.filter((item) => item.success).length
    ElMessage.success(`导入完成：成功 ${successCount} 行，失败 ${results.value.length - successCount} 行`)
  } catch {
    // 全局拦截器已提示错误
  } finally {
    importing.value = false
  }
}
</script>

<style scoped>
.json-input {
  margin: 16px 0;
}
.actions {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}
</style>
