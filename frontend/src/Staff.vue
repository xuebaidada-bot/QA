<script setup lang="ts">
import { computed,ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search,Plus } from '@element-plus/icons-vue'
import { useRoute } from 'vue-router'
import FormDialog from './FormDialog.vue'
import DataTable from './DataTable.vue'
import { api,useOffice,type Staff } from './store'
const o=useOffice(),q=ref(''),dept=ref(Number(useRoute().query.dept)||undefined)
const edit=ref<Partial<Staff>&{password:string}>()
const roles={EMPLOYEE:'员工',MANAGER:'主管',ADMIN:'管理员'}
const rows=computed(()=>o.staff.filter(s=>(!dept.value||s.deptId===dept.value)&&[s.name,s.username,s.job,s.roleName].join(' ').toLowerCase().includes(q.value.toLowerCase())))
async function save(){
  const s=edit.value!
  if(!s.deptId){ElMessage.warning('请选择所属部门');throw new Error('required')}
  await api('/employees'+(s.id?'/'+s.id:''),s)
  ElMessage.success('员工信息已保存')
  await o.refresh()
}
</script>
<template>
<section class="panel page">
  <div class="heading"><h2>{{o.can('scope:all')?'员工管理':o.user?.department+' · 部门成员'}}</h2><el-button v-if="o.can('staff:manage')" :icon="Plus" type="primary" @click="edit={role:'EMPLOYEE',active:true,password:'',deptId:dept}">新增员工</el-button></div>
  <div class="filters">
    <el-input v-model.trim="q" :prefix-icon="Search" clearable placeholder="搜索姓名、账号、职位、角色"/>
    <el-select v-if="o.can('scope:all')" v-model="dept" clearable placeholder="全部部门"><el-option v-for="d in o.departments" :key="d.id" :label="d.name" :value="d.id"/></el-select>
    <el-button @click="q='';dept=undefined">重置</el-button>
  </div>
  <DataTable :rows="rows">
    <el-table-column label="姓名" prop="name" min-width="105"/>
    <el-table-column label="账号" prop="username" min-width="115"/>
    <el-table-column label="部门" prop="department" min-width="130"/>
    <el-table-column label="职位" prop="job" min-width="135"/>
    <el-table-column label="角色" prop="roleName" min-width="82"/>
    <el-table-column label="状态" width="88"><template #default="{row}"><span class="status" :class="row.active?'APPROVED':'REJECTED'">{{row.active?'在职':'停用'}}</span></template></el-table-column>
    <el-table-column v-if="o.can('staff:manage')" label="操作" width="75" fixed="right"><template #default="{row}"><el-button :disabled="row.id===o.user?.id" type="primary" link @click="edit={...row,password:''}">编辑</el-button></template></el-table-column>
  </DataTable>
</section>
<FormDialog v-if="edit" :title="edit.id?'编辑员工':'新增员工'" :save="save" @close="edit=undefined">
  <el-form-item label="姓名" required><el-input v-model="edit.name" maxlength="32"/></el-form-item>
  <el-form-item label="账号" required><el-input v-model="edit.username" maxlength="32" placeholder="3 至 32 位字母、数字或 _ . -"/></el-form-item>
  <el-form-item :label="edit.id?'重置密码':'初始密码'" :required="!edit.id"><el-input v-model="edit.password" type="password" autocomplete="new-password" show-password :placeholder="edit.id?'留空则保持原密码':'至少 8 位'"/></el-form-item>
  <el-form-item label="所属部门" required><el-select v-model="edit.deptId"><el-option v-for="d in o.departments" :key="d.id" :value="d.id" :label="d.name"/></el-select></el-form-item>
  <el-form-item label="职位" required><el-input v-model="edit.job" maxlength="60"/></el-form-item>
  <el-form-item label="角色" required><el-radio-group v-model="edit.role"><el-radio v-for="(label,value) in roles" :key="value" :value="value">{{label}}</el-radio></el-radio-group></el-form-item>
  <el-form-item label="账号状态"><el-switch v-model="edit.active" active-text="在职" inactive-text="停用"/></el-form-item>
</FormDialog>
</template>
