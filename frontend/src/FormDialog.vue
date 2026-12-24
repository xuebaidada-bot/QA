<script setup lang="ts">
import { ref } from 'vue'
const props=defineProps<{title:string;save:()=>Promise<void>;label?:string}>()
const emit=defineEmits(['close'])
const saving=ref(false)
async function submit(){
  if(saving.value)return
  saving.value=true
  try {await props.save();emit('close')} catch { /* Request and field errors are shown at source. */ }
  finally {saving.value=false}
}
</script>
<template>
<el-dialog :model-value="true" :title="title" width="500px" :close-on-click-modal="false" :show-close="!saving" :close-on-press-escape="!saving" @close="emit('close')">
  <el-form label-position="top" @submit.prevent="submit"><slot/></el-form>
  <template #footer><el-button :disabled="saving" @click="emit('close')">取消</el-button><el-button type="primary" :loading="saving" @click="submit">{{label||'保存'}}</el-button></template>
</el-dialog>
</template>
