<script setup lang="ts">
import { computed,ref } from 'vue'
import { ElMessage,ElMessageBox } from 'element-plus'
import { Plus,OfficeBuilding } from '@element-plus/icons-vue'
import FormDialog from './FormDialog.vue'
import { api,useOffice,type Department } from './store'
const o=useOffice()
type DeptNode=Department & {children:DeptNode[]}
function children(id:number|null):DeptNode[]{return o.departments.filter(d=>d.parentId===id).map(d=>({...d,children:children(d.id)}))}
const tree=computed(()=>children(null))
const edit=ref<Partial<Department>>()
function open(d?:Department,parentId?:number){
  edit.value=d?{id:d.id,name:d.name,parentId:d.parentId}:{name:'',parentId:parentId||null}
}
async function save(){
  const d=edit.value!
  await api('/departments'+(d.id?'/'+d.id:''),d)
  ElMessage.success('部门已保存')
  await o.refresh()
}
async function remove(d:Department){
  if(!await ElMessageBox.confirm('确认删除部门「'+d.name+'」？','删除部门',{type:'warning'}).catch(()=>false))return
  await api('/departments/'+d.id,undefined,'DELETE')
  await o.refresh()
}
</script>
<template>
<section class="panel page">
  <div class="heading"><h2>组织架构</h2><el-button v-if="o.can('org:manage')" :icon="Plus" type="primary" @click="open()">新增部门</el-button></div>
  <el-tree node-key="id" :data="tree" default-expand-all :expand-on-click-node="true" :indent="24">
    <template #default="{data}">
      <div class="dept"><el-icon><OfficeBuilding/></el-icon><b>{{data.name}}</b><small>直属 {{data.members}} 人</small>
        <div class="spacer"></div>
        <el-button v-if="o.can('staff:read')&&(o.can('scope:all')||data.id===o.user?.deptId)" type="primary" link @click.stop="$router.push('/staff?dept='+data.id)">成员</el-button>
        <template v-if="o.can('org:manage')">
          <el-button type="primary" link @click.stop="open(undefined,data.id)">新增下级</el-button>
          <el-button type="primary" link @click.stop="open(data)">编辑</el-button>
          <el-button type="danger" link :disabled="!!data.members||!!data.children.length" @click.stop="remove(data)">删除</el-button>
        </template>
      </div>
    </template>
  </el-tree>
</section>
<FormDialog v-if="edit" :title="edit.id?'编辑部门':'新增部门'" :save="save" @close="edit=undefined">
  <el-form-item label="部门名称" required><el-input v-model="edit.name" maxlength="60"/></el-form-item>
  <el-form-item label="上级部门"><el-select v-model="edit.parentId" clearable placeholder="无上级部门">
    <el-option v-for="d in o.departments" :key="d.id" :value="d.id" :label="d.name" :disabled="edit.id===d.id"/>
  </el-select></el-form-item>
</FormDialog>
</template>
