<template>
  <div class="auth-card">
    <h2>注册投稿账号</h2>
    <p class="sub">输入邮箱，系统会生成初始密码并写入模拟邮箱</p>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="邮箱" prop="email">
        <el-input v-model="form.email" placeholder="用于接收初始密码" autocomplete="email" />
      </el-form-item>
      <el-button type="primary" :loading="loading" native-type="submit" class="full">注册</el-button>
    </el-form>
    <el-alert
      class="notice"
      type="info"
      :closable="false"
      show-icon
      title="注册成功后会自动跳转到“模拟收件箱”，在那里可以查看系统生成的初始密码。"
    />
    <p class="hint">
      已有账号？<router-link to="/login">去登录</router-link>
      ｜<router-link to="/mailbox">模拟收件箱</router-link>
    </p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '../api/auth'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({ email: '' })
const rules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ]
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    await register({ email: form.email })
    ElMessage.success('注册成功，正在打开模拟收件箱')
    router.push({ path: '/mailbox', query: { email: form.email } })
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-card h2 {
  margin: 0 0 4px;
}
.notice {
  margin-top: 16px;
}
.hint {
  color: #909399;
  text-align: center;
  margin-top: 16px;
}
</style>
