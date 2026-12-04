<template>
  <div class="page-card">
    <div class="page-head">
      <div>
        <h2>模拟收件箱</h2>
        <p class="sub">演示用：输入邮箱查看模拟邮件，点击「查看内容」可看到初始密码。</p>
      </div>
      <router-link to="/login">返回登录</router-link>
    </div>

    <el-alert
      type="warning"
      :closable="false"
      show-icon
      title="这是本地演示功能：知道邮箱即可查看该邮箱的模拟邮件。正式系统应接入真实邮件服务。"
    />

    <div class="search-bar">
      <el-input
        v-model="email"
        placeholder="请输入注册时使用的邮箱"
        @keyup.enter="search"
      />
      <el-button type="primary" :loading="loading" @click="search">查看邮件</el-button>
    </div>

    <MailTable :items="items" :loading="loading" />

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="search"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import MailTable from '../components/MailTable.vue'
import { getInbox } from '../api/mail'

const route = useRoute()
const email = ref('')
const items = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const loading = ref(false)

async function search() {
  if (!email.value.trim()) {
    return
  }
  loading.value = true
  try {
    const res = await getInbox(email.value.trim(), page.value, size.value)
    items.value = res.data.items
    total.value = res.data.total
  } catch {
    // 全局拦截器已提示错误
  } finally {
    loading.value = false
  }
}

function handleSizeChange() {
  page.value = 1
  search()
}

onMounted(() => {
  if (typeof route.query.email === 'string') {
    email.value = route.query.email
    search()
  }
})
</script>

<style scoped>
.search-bar {
  display: flex;
  gap: 12px;
  margin: 16px 0;
}
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
