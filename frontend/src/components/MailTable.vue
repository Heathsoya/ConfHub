<template>
  <el-table :data="items" v-loading="loading" border>
    <el-table-column prop="toEmail" label="收件人" min-width="200" />
    <el-table-column prop="subject" label="主题" min-width="220" />
    <el-table-column prop="mailType" label="类型" width="130" />
    <el-table-column prop="createdAt" label="时间" width="180" />
    <el-table-column label="操作" width="110" fixed="right">
      <template #default="{ row }">
        <el-button link type="primary" @click="openMail(row)">查看内容</el-button>
      </template>
    </el-table-column>
  </el-table>

  <el-dialog v-model="visible" title="邮件内容" width="640px">
    <el-alert
      v-if="currentPassword"
      class="password-alert"
      type="success"
      :closable="false"
      :title="`初始密码：${currentPassword}`"
    />
    <pre class="mail-content">{{ currentContent }}</pre>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'

defineProps({
  items: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false }
})

const visible = ref(false)
const currentContent = ref('')
const currentPassword = ref('')

function openMail(row) {
  currentContent.value = row.content || ''
  currentPassword.value = extractPassword(currentContent.value)
  visible.value = true
}

function extractPassword(content) {
  const line = content.split('\n').find((item) => item.startsWith('初始密码：'))
  return line ? line.substring('初始密码：'.length).trim() : ''
}
</script>

<style scoped>
.password-alert {
  margin-bottom: 12px;
}

.mail-content {
  max-height: 60vh;
  overflow: auto;
}
</style>
