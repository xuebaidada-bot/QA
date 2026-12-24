<script setup lang="ts">
import { ref,computed } from 'vue'
import { Search,Calendar,Wallet } from '@element-plus/icons-vue'
import { useRoute } from 'vue-router'
import { useOffice,serial } from './store'
import SheetList from './SheetList.vue'
const o=useOffice(),route=useRoute()
const kind=ref(route.query.kind||''),status=ref(route.query.status||''),q=ref(''),byMe=ref(route.query.by==='me')
const source=computed(()=>route.path==='/mine'?o.mine:route.path==='/todo'?o.todo:byMe.value?o.done:o.forms.filter(f=>f.status!=='PENDING'))
const rows=computed(()=>source.value.filter(f=>(!kind.value||kind.value===f.kind)&&(!status.value||status.value===f.status)&&
  [serial(f),f.reason,f.category,f.applicant,f.department].join(' ').toLowerCase().includes(q.value.toLowerCase())))
</script>
<template>
<section class="panel page">
  <div class="heading"><h2>{{route.name}}</h2>
    <div v-if="route.path==='/mine'&&o.can('form:create')" class="actions">
      <el-button type="primary" :icon="Calendar" @click="o.applying='LEAVE'">请假申请</el-button>
      <el-button :icon="Wallet" @click="o.applying='EXPENSE'">报销申请</el-button>
    </div>
  </div>
  <div class="filters">
    <el-input v-model.trim="q" clearable :prefix-icon="Search" placeholder="搜索单号、申请人、事由"/>
    <el-select v-model="kind" placeholder="全部类型" clearable><el-option label="请假" value="LEAVE"/><el-option label="报销" value="EXPENSE"/></el-select>
    <el-select v-if="route.path!=='/todo'" v-model="status" placeholder="全部状态" clearable>
      <el-option v-if="route.path==='/mine'" label="待审批" value="PENDING"/><el-option label="已通过" value="APPROVED"/><el-option label="已驳回" value="REJECTED"/>
    </el-select>
    <el-checkbox v-if="route.path==='/history'" v-model="byMe">仅我审批</el-checkbox>
    <el-button @click="q='';kind='';status='';byMe=false">重置</el-button>
  </div>
  <SheetList :rows="rows"/>
</section>
</template>
