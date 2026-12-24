<script setup lang="ts">
import { ref,watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useOffice, api, days, labels, serial, summary, type Status } from './store'
import FormDialog from './FormDialog.vue'
const o=useOffice()
const category=ref(''),reason=ref(''),range=ref<string[]>([]),amount=ref<number>(),note=ref('')
const categories={LEAVE:['年假','事假','病假','调休','婚假','其他'],EXPENSE:['差旅费','交通费','办公费','招待费','其他']}
const events=ref<{action:Status|'SUBMITTED';actor:string;happenedAt:string;note:string}[]>([])
const saving=ref(false)
watch(()=>o.applying,kind=>{
  if(kind){category.value=categories[kind][0]; reason.value='';range.value=[];amount.value=undefined}
})
watch(()=>o.selected,async sheet=>{
  events.value=[];note.value=''
  if(sheet) {
    const data=await api<typeof events.value>('/forms/'+sheet.id+'/events')
    if(o.selected?.id===sheet.id)events.value=data
  }
})
async function submit(){
  const leave=o.applying==='LEAVE'
  if(!reason.value.trim() || (leave?!range.value?.length:!amount.value)) {
    ElMessage.warning('请完整填写申请信息'); throw new Error('required')
  }
  await api('/forms',{kind:o.applying,category:category.value,reason:reason.value,startDate:range.value?.[0],endDate:range.value?.[1],amount:amount.value})
  ElMessage.success('申请已提交，可在我的申请中查看')
  o.applying=undefined
  await o.refresh()
}
async function decide(action:'APPROVED'|'REJECTED'){
  if(action==='REJECTED'&&!note.value.trim())return ElMessage.warning('请填写驳回原因')
  if(saving.value)return
  saving.value=true
  try{
    await api('/forms/'+o.selected!.id+'/decision',{action,note:note.value})
    o.selected=undefined
    ElMessage.success(labels[action])
  }finally{saving.value=false;await o.refresh()}
}
</script>
<template>
<FormDialog v-if="o.applying" :title="labels[o.applying]" label="提交申请" :save="submit" @close="o.applying=undefined">
  <el-form-item :label="o.applying==='LEAVE'?'假期类型':'费用类型'" required>
    <el-select v-model="category"><el-option v-for="c in categories[o.applying]" :key="c" :value="c"/></el-select>
  </el-form-item>
  <el-form-item v-if="o.applying==='LEAVE'" label="请假日期" required>
    <el-date-picker type="daterange" v-model="range" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" style="width:100%"/>
    <small v-if="range?.length">共 {{days(range[0],range[1])}} 个自然日</small>
  </el-form-item>
  <el-form-item v-else label="报销金额（元）" required>
    <el-input-number v-model="amount" :min="0.01" :precision="2" :max="9999999999.99" :controls="false" placeholder="请输入金额"/>
  </el-form-item>
  <el-form-item label="申请事由" required><el-input type="textarea" v-model="reason" :rows="4" maxlength="800" show-word-limit placeholder="请填写具体事由"/></el-form-item>
</FormDialog>
<el-drawer v-if="o.selected" :model-value="true" :title="labels[o.selected.kind]" size="470px" @close="o.selected=undefined">
  <div class="detail">
    <div class="heading"><span>{{serial(o.selected)}}</span><span class="status" :class="o.selected.status">{{labels[o.selected.status]}}</span></div>
    <p>{{o.selected.applicant}} · {{o.selected.department}}</p>
    <h3>{{summary(o.selected)}}</h3>
    <p v-if="o.selected.kind==='LEAVE'">{{o.selected.startDate}} 至 {{o.selected.endDate}}</p>
    <div class="body">{{o.selected.reason}}</div>
  </div>
  <h3>流程记录</h3>
  <el-timeline>
    <el-timeline-item v-for="e in events" :key="e.action" :timestamp="e.happenedAt" :type="e.action==='REJECTED'?'danger':'primary'">
      <b>{{e.actor}} · {{labels[e.action]}}</b><div class="body">{{e.note}}</div>
    </el-timeline-item>
    <el-timeline-item v-if="o.selected.status==='PENDING'">等待主管或管理员审批</el-timeline-item>
  </el-timeline>
  <template v-if="o.can('form:review') && o.selected.status==='PENDING' && o.selected.applicantId!==o.user?.id">
    <h3>审批意见</h3><el-input v-model="note" type="textarea" placeholder="请输入审批意见，驳回时必填" :rows="4" maxlength="500" show-word-limit/>
    <div class="decision"><el-button type="danger" plain :disabled="saving" @click="decide('REJECTED')">驳回</el-button><el-button type="primary" :loading="saving" @click="decide('APPROVED')">通过</el-button></div>
  </template>
</el-drawer>
<el-dialog v-if="o.reading" :model-value="true" :title="o.reading.title" width="590px" @close="o.reading=undefined">
  <small>{{o.reading.category}}　{{o.reading.department}} · {{o.reading.author}}　{{o.reading.createdAt}}</small>
  <p class="body">{{o.reading.body}}</p>
</el-dialog>
</template>
