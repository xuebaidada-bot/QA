<script setup lang="ts">
import { Calendar,Wallet } from '@element-plus/icons-vue'
import { useOffice,labels,summary,serial,type Sheet } from './store'
import DataTable from './DataTable.vue'
defineProps<{rows:Sheet[];compact?:boolean}>()
const o=useOffice()
</script>
<template>
<DataTable :rows="rows" :compact="compact" @open="(f:Sheet)=>o.selected=f">
  <el-table-column v-if="!compact" label="单据编号" min-width="168"><template #default="{row}">{{serial(row)}}</template></el-table-column>
  <el-table-column label="申请类型" min-width="144">
    <template #default="{row}">
      <div class="type"><span class="tile" :class="row.kind==='LEAVE'?'purple':'blue'"><el-icon><component :is="row.kind==='LEAVE'?Calendar:Wallet"/></el-icon></span>
        <div>{{labels[row.kind as Sheet['kind']]}}<small>{{summary(row)}}</small></div></div>
    </template>
  </el-table-column>
  <el-table-column label="申请人" min-width="105" show-overflow-tooltip><template #default="{row}">{{row.applicant}}<small>{{row.department}}</small></template></el-table-column>
  <el-table-column v-if="!compact" label="申请事由" prop="reason" min-width="130" show-overflow-tooltip/>
  <el-table-column label="提交时间" :min-width="compact?111:154">
    <template #default="{row}"><span class="time">{{row.createdAt.slice(compact?5:0)}}</span></template>
  </el-table-column>
  <el-table-column label="状态" width="89"><template #default="{row}"><span class="status" :class="row.status">{{labels[row.status as Sheet['status']]}}</span></template></el-table-column>
  <el-table-column label="操作" align="center" width="68" fixed="right">
    <template #default="{row}"><el-button link type="primary" @click.stop="o.selected=row">{{row.applicantId!==o.user?.id&&row.status==='PENDING'?'审批':'详情'}}</el-button></template>
  </el-table-column>
</DataTable>
</template>
