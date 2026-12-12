<template>
  <el-container class="app-shell">
    <el-header class="app-header">
      <div class="brand" @click="router.push('/')">ConfHub</div>
      <div class="nav">
        <el-button text @click="router.push('/')">首页</el-button>
        <el-button text @click="router.push('/cfp')">征文</el-button>
        <el-button text @click="router.push('/experts')">专家</el-button>
        <el-button text @click="router.push('/reports')">报告</el-button>
        <el-button text @click="router.push('/schedule')">日程</el-button>
        <el-button text @click="router.push('/notices')">通知</el-button>
        <el-button text @click="router.push('/attendee-register')">报名</el-button>
        <el-divider direction="vertical" />
        <template v-if="auth.isLoggedIn">
          <el-badge
            :value="notificationStore.unreadCount"
            :hidden="notificationStore.unreadCount === 0"
            :max="99"
          >
            <el-button text @click="router.push('/notifications')">通知</el-button>
          </el-badge>
          <span class="user-email">{{ auth.user.email }}</span>
          <el-tag v-for="role in auth.roles" :key="role" size="small" type="info">
            {{ roleLabel(role) }}
          </el-tag>
          <el-button text @click="router.push('/mail/my')">我的邮件</el-button>
          <el-button text @click="router.push('/papers')">我的论文</el-button>
          <el-button text @click="router.push('/profile')">个人资料</el-button>
          <el-button v-if="auth.roles.includes('REVIEWER')" text @click="router.push('/reviewer/workbench')">评审工作台</el-button>
          <el-button v-if="auth.roles.includes('REVIEWER')" text @click="router.push('/reviewer/bidding')">竞标</el-button>
          <el-button v-if="auth.roles.includes('REVIEWER')" text @click="router.push('/reviewer/profile')">评审资料</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/papers')">论文管理</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/content')">内容管理</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/registrations')">报名管理</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/assignment-policy')">自动分配</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/stats')">统计</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/alerts')">提醒</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/experts')">报告专家</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/reviewers/import')">评审专家导入</el-button>
          <el-button v-if="auth.isAdmin" text @click="router.push('/admin/mailbox')">模拟邮箱</el-button>
          <el-button text type="danger" @click="handleLogout">退出</el-button>
        </template>
        <template v-else>
          <el-button text @click="router.push('/mailbox')">模拟收件箱</el-button>
          <el-button text @click="router.push('/login')">登录</el-button>
          <el-button type="primary" @click="router.push('/register')">注册</el-button>
        </template>
      </div>
    </el-header>
    <el-main>
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'
import { useNotificationStore } from './stores/notifications'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const notificationStore = useNotificationStore()

watch(
  () => [auth.isLoggedIn, route.fullPath],
  () => {
    if (auth.isLoggedIn) {
      notificationStore.refresh()
    } else {
      notificationStore.clear()
    }
  },
  { immediate: true }
)

const roleLabels = {
  ADMIN: '管理员',
  AUTHOR: '作者',
  REVIEWER: '评审专家',
  SPEAKER: '报告专家'
}

function roleLabel(role) {
  return roleLabels[role] || role
}

async function handleLogout() {
  await auth.logout()
  notificationStore.clear()
  router.push('/login')
}
</script>

<style scoped>
.app-shell {
  min-height: 100vh;
}
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  height: auto;
  min-height: 60px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  padding: 0 32px;
}
.brand {
  font-size: 22px;
  font-weight: 700;
  color: #409eff;
  cursor: pointer;
}
.nav {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 2px;
}
.user-email {
  color: #606266;
  margin-right: 4px;
}
</style>
