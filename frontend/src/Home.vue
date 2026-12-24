<script setup lang="ts">
import { computed,ref } from 'vue'
import { ArrowRight, Calendar, Wallet, Tickets, Finished, Document, Bell, Clock } from '@element-plus/icons-vue'
import { useOffice, type Sheet } from './store'
import SheetList from './SheetList.vue'
const o=useOffice()
const now=new Date()
const date=now.toLocaleDateString('zh-CN',{year:'numeric',month:'long',day:'numeric',weekday:'long'}).replace('星期','  星期')
const greeting=now.getHours()<6?'夜深了':now.getHours()<12?'上午好':now.getHours()<14?'中午好':now.getHours()<18?'下午好':'晚上好'
const review=o.can('form:review')
const cards=computed(()=>[
  ...(review?[
    {label:'待我审批',icon:Tickets,value:o.todo.length,to:'/todo',tone:'purple'},
    {label:'我已审批',icon:Finished,value:o.done.length,to:'/history?by=me',tone:'green'}
  ]:[
    {label:'审批中',icon:Clock,value:o.mine.filter(i=>i.status==='PENDING').length,to:'/mine?status=PENDING',tone:'purple'},
    {label:'已通过',icon:Finished,value:o.mine.filter(i=>i.status==='APPROVED').length,to:'/mine?status=APPROVED',tone:'green'}
  ]),
  {label:'我的申请',icon:Document,value:o.mine.length,to:'/mine',tone:'blue'},
  {label:'未读公告',icon:Bell,value:o.unread,to:'/notices?unread=1',tone:'orange'}
])
const tab=ref('')
const rows=computed<Sheet[]>(()=> (review?o.todo:o.mine).filter(s=>!tab.value||s.kind===tab.value).slice(0,5))
</script>
<template>
<section class="hero">
  <h1>{{greeting}}，{{o.user?.name}}<svg width="29" height="29" viewBox="0 0 32 32" fill="none" aria-hidden="true"><circle cx="16" cy="16" r="8" fill="#ffb832"/><path v-for="i in 8" :key="i" :transform="'rotate('+45*i+' 16 16)'" d="M16 2v3" stroke="#ffa525" stroke-width="2.3" stroke-linecap="round"/></svg></h1>
  <p>{{date}}</p>
  <div v-if="o.can('form:create')" class="actions">
    <el-button type="primary" :icon="Calendar" @click="o.applying='LEAVE'">请假申请</el-button>
    <el-button :icon="Wallet" @click="o.applying='EXPENSE'">报销申请</el-button>
  </div>
</section>
<div class="cards">
  <router-link v-for="c in cards" :key="c.label" :to="c.to" class="panel stat">
    <span class="tile" :class="c.tone"><el-icon><component :is="c.icon"/></el-icon></span>
    <div>{{c.label}}<strong>{{c.value}}</strong></div>
    <el-icon><ArrowRight/></el-icon>
  </router-link>
</div>
<div class="columns">
  <section class="panel tasks">
    <div class="heading"><h2>{{review?'待我审批':'我的申请'}}</h2>
      <router-link class="more" :to="{path:review?'/todo':'/mine',query:{kind:tab||undefined}}">查看全部<el-icon><ArrowRight/></el-icon></router-link>
    </div>
    <div class="tabs">
      <button v-for="(title,k) in {'':'全部',LEAVE:'请假',EXPENSE:'报销'}" :key="k" :class="{chosen:tab===k}" @click="tab=k">{{title}}</button>
    </div>
    <SheetList :rows="rows" compact/>
  </section>
  <section class="panel news">
    <div class="heading"><h2>最新公告</h2><router-link class="more" to="/notices">查看全部<el-icon><ArrowRight/></el-icon></router-link></div>
    <button v-for="n in o.notices.slice(0,5)" :key="n.id" class="story" @click="o.openNotice(n)">
      <span class="title"><i v-if="n.pinned">置顶</i><b>{{n.title}}</b></span>
      <small>{{n.department}}<em/>{{n.createdAt.slice(0,10)}}<span v-if="!n.seen" class="dot"/></small>
    </button>
    <el-empty v-if="!o.notices.length" description="暂无公告" :image-size="80"/>
  </section>
</div>
</template>
