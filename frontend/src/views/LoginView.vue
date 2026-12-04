<template>
  <div class="auth-card">
    <h2>登录</h2>
    <p class="sub">使用邮箱和初始密码登录</p>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="邮箱" prop="email">
        <el-input v-model="form.email" placeholder="请输入邮箱" autocomplete="username" />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          placeholder="请输入密码"
          autocomplete="current-password"
        />
      </el-form-item>
      <el-button type="primary" :loading="loading" native-type="submit" class="full">登录</el-button>
    </el-form>
    <p class="hint">
      还没有账号？<router-link to="/register">注册投稿账号</router-link>
      ｜<router-link to="/mailbox">查看模拟收件箱</router-link>
    </p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ email: '', password: '' })
const rules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    const user = await auth.login(form.email, form.password)
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    if (redirect) {
      router.push(redirect)
    } else {
      router.push(user.roles.includes('ADMIN') ? '/admin/mailbox' : '/profile')
    }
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
.hint {
  color: #909399;
  text-align: center;
  margin-top: 16px;
}
</style>
