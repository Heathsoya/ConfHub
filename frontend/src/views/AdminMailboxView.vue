<template>
  <div class="page-card">
    <div class="page-head">
      <div>
        <h2>模拟邮箱</h2>
        <p class="sub">点击每行的「查看内容」，账号创建邮件会单独显示初始密码。</p>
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
import { listMailOutbox } from '../api/admin'

const items = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await listMailOutbox({ page: page.value, size: size.value })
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
