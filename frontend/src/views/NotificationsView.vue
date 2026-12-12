<template>
  <div class="page-card notifications-page">
    <div class="page-head">
      <div>
        <h2>通知中心</h2>
        <p class="sub">论文提交、评审分配、评审返回、修改请求和录用决定都会在这里通知你。</p>
      </div>
      <div class="head-actions">
        <el-switch
          v-model="unreadOnly"
          active-text="只看未读"
          @change="search"
        />
        <el-button :disabled="!hasUnread" @click="readAll">全部已读</el-button>
      </div>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <template v-else>
      <el-empty v-if="rows.length === 0" description="暂无通知" />
      <div v-else class="notification-list">
        <el-card
          v-for="item in rows"
          :key="item.id"
          shadow="never"
          class="notification-card"
          :class="{ unread: !item.read }"
        >
          <div class="notification-head">
            <div class="notification-title">
              <el-badge v-if="!item.read" is-dot />
              <strong>{{ item.title }}</strong>
              <el-tag size="small" type="info">{{ typeLabel(item.type) }}</el-tag>
            </div>
            <span class="muted">{{ formatDateTime(item.createdAt) }}</span>
          </div>
          <p class="notification-content">{{ item.content }}</p>
          <div class="notification-actions">
            <el-link
              v-if="paperLink(item)"
              type="primary"
              @click="router.push(paperLink(item))"
            >
              查看相关论文
            </el-link>
            <el-button v-if="!item.read" link type="primary" @click="markRead(item)">
              标为已读
            </el-button>
          </div>
        </el-card>
      </div>

      <div class="pager">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          layout="total, prev, pager, next"
          background
          @current-change="load"
        />
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  listNotifications,
  markAllNotificationsRead,
  markNotificationRead
} from '../api/notification'
import { useAuthStore } from '../stores/auth'
import { useNotificationStore } from '../stores/notifications'
import { formatDateTime } from '../utils/format'

const router = useRouter()
const auth = useAuthStore()
const notificationStore = useNotificationStore()
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const unreadOnly = ref(false)
const loading = ref(false)

const hasUnread = computed(() => notificationStore.unreadCount > 0)

const typeLabels = {
  PAPER_SUBMITTED: '论文提交',
  REVIEW_ASSIGNED: '评审任务',
  REVIEW_SUBMITTED: '评审提交',
  REVIEW_RETURNED: '评审返回',
  REVISION_REQUESTED: '修改请求',
  DECISION: '录用决定',
  ROUND_PUBLISHED: '方案发布'
}

function typeLabel(type) {
  return typeLabels[type] || type
}

function paperLink(item) {
  if (item.relatedType !== 'PAPER' || !item.relatedId) {
    return ''
  }
  if (auth.isAdmin) {
    return `/admin/papers/${item.relatedId}`
  }
  if (auth.roles.includes('REVIEWER')) {
    return '/reviewer/workbench'
  }
  return `/papers/${item.relatedId}`
}

async function load() {
  loading.value = true
  try {
    const res = await listNotifications({
      unread: unreadOnly.value || undefined,
      page: page.value,
      size
    })
    const data = res.data || {}
    rows.value = data.items || []
    total.value = data.total || 0
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

async function markRead(item) {
  try {
    await markNotificationRead(item.id)
    await load()
    await notificationStore.refresh()
  } catch {
    // 全局拦截器已提示错误
  }
}

async function readAll() {
  try {
    await markAllNotificationsRead()
    ElMessage.success('已全部标为已读')
    await load()
    await notificationStore.refresh()
  } catch {
    // 全局拦截器已提示错误
  }
}

onMounted(load)
</script>

<style scoped>
.notifications-page {
  max-width: 960px;
}
.head-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}
.notification-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.notification-card.unread {
  border-color: #409eff;
}
.notification-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.notification-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.notification-content {
  color: #606266;
  line-height: 1.7;
  margin: 10px 0;
}
.notification-actions {
  display: flex;
  justify-content: flex-end;
  gap: 16px;
}
.muted {
  color: #909399;
  font-size: 12px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
