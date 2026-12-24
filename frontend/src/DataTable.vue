<script setup lang="ts" generic="T extends object">
import { ref,computed,watch } from 'vue'
const props=defineProps<{rows:T[];compact?:boolean}>()
defineEmits<{open:[row:T]}>()
const page=ref(1),size=ref(10)
watch(()=>props.rows,()=>{page.value=1})
const visible=computed(()=>props.compact ? props.rows : props.rows.slice((page.value-1)*size.value,page.value*size.value))
</script>
<template>
<el-table :data="visible" :row-key="'id'" @row-click="(row:T)=>$emit('open',row)">
  <slot/>
  <template #empty><el-empty :image-size="72" description="暂无记录"/></template>
</el-table>
<el-pagination v-if="!compact && rows.length" v-model:current-page="page" v-model:page-size="size" :page-sizes="[10,20,50]" :total="rows.length" background layout="total, prev, pager, next, sizes" :pager-count="5"/>
</template>
