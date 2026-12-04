<template>
  <div class="page-card">
    <div class="page-head">
      <div>
        <h2>我的邮件</h2>
        <p class="sub">这里只显示发给当前登录邮箱的模拟邮件，点击「查看内容」查看正文。</p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>

    <MailTable :items="items" :loading="loading" />

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import MailTable from '../components/MailTable.vue'
import { getMyMail } from '../api/mail'

const items = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await getMyMail(page.value, size.value)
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
  load()
}

onMounted(load)
</script>

<style scoped>
.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
