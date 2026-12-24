<script setup lang="ts">
import { computed,ref } from 'vue'
import { ElMessage,ElMessageBox } from 'element-plus'
import { Search,Plus } from '@element-plus/icons-vue'
import { useRoute } from 'vue-router'
import FormDialog from './FormDialog.vue'
import DataTable from './DataTable.vue'
import { api,useOffice,type Notice } from './store'
const o=useOffice(),q=ref(''),unread=ref(!!useRoute().query.unread)
const draft=ref<{title:string;category:string;body:string;pinned:boolean}>()
const rows=computed(()=>o.notices.filter(n=>(!unread.value||!n.seen)&&[n.title,n.body,n.category,n.department].join(' ').includes(q.value)))
async function save(){
  await api('/notices',draft.value)
  ElMessage.success('公告已发布')
  q.value='';unread.value=false
  await o.refresh()
}
async function remove(n:Notice){
  if(!await ElMessageBox.confirm('确认撤下「'+n.title+'」？','撤下公告',{type:'warning'}).catch(()=>false))return
  await api('/notices/'+n.id,undefined,'DELETE')
  await o.refresh()
}
</script>
<template>
<section class="panel page">
  <div class="heading"><h2>公告中心</h2><el-button v-if="o.can('notice:manage')" :icon="Plus" type="primary" @click="draft={title:'',category:'行政通知',body:'',pinned:false}">发布公告</el-button></div>
  <div class="filters"><el-input v-model.trim="q" :prefix-icon="Search" placeholder="搜索标题、内容、部门" clearable/><el-checkbox v-model="unread">仅看未读</el-checkbox></div>
  <DataTable :rows="rows" @open="o.openNotice">
    <el-table-column label="公告标题" min-width="250"><template #default="{row}"><span class="title"><i v-if="row.pinned">置顶</i>{{row.title}}<span v-if="!row.seen" class="dot"/></span></template></el-table-column>
    <el-table-column label="类别" min-width="110" prop="category"/>
    <el-table-column label="发布人" min-width="110" prop="author"/>
    <el-table-column label="发布时间" min-width="160" prop="createdAt"/>
    <el-table-column label="操作" fixed="right" :width="o.can('notice:manage')?120:72"><template #default="{row}">
      <el-button link type="primary" @click.stop="o.openNotice(row)">查看</el-button>
      <el-button v-if="o.can('notice:manage')" link type="danger" @click.stop="remove(row)">撤下</el-button>
    </template></el-table-column>
  </DataTable>
</section>
<FormDialog v-if="draft" title="发布公告" label="发布" :save="save" @close="draft=undefined">
  <el-form-item label="公告标题" required><el-input v-model="draft.title" maxlength="100"/></el-form-item>
  <el-form-item label="类别"><el-select v-model="draft.category"><el-option v-for="s in ['行政通知','财务通知','重要通知','员工活动','培训通知','系统维护']" :key="s" :value="s"/></el-select></el-form-item>
  <el-form-item label="正文" required><el-input v-model="draft.body" type="textarea" :rows="7" maxlength="10000" show-word-limit/></el-form-item>
  <el-checkbox v-model="draft.pinned">置顶公告</el-checkbox>
</FormDialog>
</template>
