<template>
  <div class="content-file-field">
    <input type="file" :accept="accept" @change="onChange" />
    <div class="file-tip">
      <span v-if="fileName">已选择：{{ fileName }}</span>
      <span>{{ tip }}</span>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

// 只负责“选文件 + 把 File 交给父组件”；上传跟随表单一起提交。
// 父组件通过 :key 重置本组件，从而清空原生 input 的已选文件。
defineProps({
  accept: { type: String, default: '' },
  tip: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])
const fileName = ref('')

function onChange(event) {
  const file = event.target.files?.[0] || null
  fileName.value = file ? file.name : ''
  emit('update:modelValue', file)
}
</script>

<style scoped>
.content-file-field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.file-tip {
  display: flex;
  flex-direction: column;
  color: #909399;
  font-size: 12px;
  line-height: 1.5;
}
</style>
