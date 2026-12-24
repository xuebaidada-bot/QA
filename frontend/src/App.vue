<script setup lang="ts">
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowDown, Bell, Expand, Fold, SwitchButton, Lock, User, Close, Refresh } from '@element-plus/icons-vue'
import { useOffice,api, type User as Account } from './store'
import { pages, setupPages, router } from './router'
import Dialogs from './Dialogs.vue'
import { ElConfigProvider } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
const o=useOffice(), route=useRoute()
const menu=computed(()=>pages.filter(p=>o.can(p.permission)))
const ready=ref(false), loading=ref(true), busy=ref(false), failure=ref(false)
const name=ref(''), password=ref(''), refreshing=ref(false)
async function enter(){
  await o.refresh()
  await setupPages()
  ready.value=true
}
async function login(){
  if(busy.value||!name.value||!password.value) return
  busy.value=true
  try { await o.login(name.value,password.value); await enter() }
  finally { busy.value=false }
}
async function start(){
  failure.value=false;loading.value=true
  try{
    o.demo=(await api<{demo:boolean}>('/config')).demo
    if(sessionStorage.token) o.user=await api<Account>('/me')
    else if(o.demo && !sessionStorage.manual && !location.search.includes('login')) await o.login('admin','Yunxu@2026')
    if(o.user) await enter()
  }catch {failure.value=true}
  finally {loading.value=false}
}
async function refresh(){
  refreshing.value=true
  try {await o.refresh()} finally{setTimeout(()=>refreshing.value=false,400)}
}
function focus(){ if(ready.value) void o.refresh() }
onMounted(()=>{start();window.addEventListener('focus',focus)})
onBeforeUnmount(()=>window.removeEventListener('focus',focus))
function toggle(){ if(matchMedia('(max-width: 800px)').matches) o.mobile=!o.mobile; else o.folded=!o.folded }
</script>
<template>
<ElConfigProvider :locale="zhCn">
<div v-if="loading" class="loading" v-loading="true"></div>
<div v-else-if="!ready" class="login">
  <form class="panel" @submit.prevent="login">
    <div class="brand"><img src="/logo.svg">智企云</div>
    <template v-if="failure"><p>连接办公服务失败，请检查服务状态</p><el-button type="primary" @click="start">重新连接</el-button></template>
    <template v-else>
      <h2>登录协同办公平台</h2>
      <el-input v-model.trim="name" size="large" :prefix-icon="User" placeholder="请输入账号" autocomplete="username"/>
      <el-input v-model="password" size="large" :prefix-icon="Lock" placeholder="请输入密码" type="password" autocomplete="current-password" show-password/>
      <el-button type="primary" native-type="submit" size="large" :loading="busy" :disabled="!name||!password">登录</el-button>
      <div v-if="o.demo" class="demo"><p>选择演示角色，自动填入账号和密码</p>
        <el-button v-for="(label,id) in {employee:'员工',manager:'主管',admin:'管理员'}" :key="id" @click="name=id;password='Yunxu@2026'">{{label}}</el-button>
      </div>
    </template>
  </form>
</div>
<div v-else-if="o.user" :class="['workspace',{folded:o.folded,mobile:o.mobile}]">
  <div v-if="o.mobile" class="veil" @click="o.mobile=false"></div>
  <aside>
    <div class="brand"><img src="/logo.svg"><span>智企云</span><el-icon class="mobile-close" @click="o.mobile=false"><Close/></el-icon></div>
    <nav>
      <template v-for="(p,i) in menu" :key="p.path">
        <small v-if="p.group && menu[i-1]?.group!==p.group">{{p.group}}</small>
        <router-link :to="p.path" :title="p.title" @click="o.mobile=false"><el-icon><component :is="p.icon"/></el-icon>
          <span>{{p.title}}</span><b v-if="p.path==='/todo' && o.todo.length">{{o.todo.length}}</b>
        </router-link>
      </template>
    </nav>
    <button class="exit" @click="o.logout"><el-icon><SwitchButton/></el-icon><span>退出登录</span></button>
  </aside>
  <div class="right">
    <header>
      <button aria-label="切换菜单" @click="toggle"><el-icon><component :is="o.folded?Expand:Fold"/></el-icon></button>
      <span class="divider"></span>
      <div class="crumb"><span v-if="route.meta.group">{{route.meta.group}}<i>/</i></span>{{route.name}}</div>
      <div class="spacer"></div>
      <button title="刷新数据" @click="refresh"><el-icon :class="{'is-loading':refreshing}"><Refresh/></el-icon></button>
      <button class="bell" title="公告中心" @click="router.push('/notices')"><el-icon><Bell/></el-icon><i v-if="o.unread"/></button>
      <span class="divider"></span>
      <el-dropdown trigger="click" @command="o.logout">
        <button class="profile"><div class="avatar">{{o.user.name[0]}}</div><span>{{o.user.name}}<small>{{o.user.roleName}}</small></span><el-icon><ArrowDown/></el-icon></button>
        <template #dropdown><el-dropdown-menu>
          <el-dropdown-item disabled>{{o.user.department}} · {{o.user.job}}</el-dropdown-item>
          <el-dropdown-item :icon="SwitchButton" divided>{{o.demo?'切换账号 / 退出登录':'退出登录'}}</el-dropdown-item>
        </el-dropdown-menu></template>
      </el-dropdown>
    </header>
    <main><router-view :key="route.fullPath"/></main>
  </div>
  <Dialogs/>
</div>
</ElConfigProvider>
</template>
