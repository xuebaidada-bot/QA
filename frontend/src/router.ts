import { createRouter, createWebHashHistory } from 'vue-router'
import { House, Document, Finished, Tickets, OfficeBuilding, User, Bell, Files } from '@element-plus/icons-vue'
import Home from './Home.vue'
import { useOffice } from './store'

const forms=()=>import('./Forms.vue')
export const pages=[
  {path:'/',title:'工作台',icon:House,group:'',permission:'form:read',component:Home},
  {path:'/mine',title:'我的申请',icon:Document,group:'流程审批',permission:'form:read',component:forms},
  {path:'/todo',title:'待我审批',icon:Tickets,group:'流程审批',permission:'form:review',component:forms},
  {path:'/history',title:'审批记录',icon:Finished,group:'流程审批',permission:'form:review',component:forms},
  {path:'/org',title:'组织架构',icon:OfficeBuilding,group:'组织管理',permission:'org:read',component:()=>import('./Org.vue')},
  {path:'/staff',title:'员工管理',icon:User,group:'组织管理',permission:'staff:read',component:()=>import('./Staff.vue')},
  {path:'/notices',title:'公告中心',icon:Bell,group:'信息中心',permission:'notice:read',component:()=>import('./Notices.vue')}
]
export const router=createRouter({history:createWebHashHistory(),routes:[
  {path:'/:any(.*)*',component:Files}
]})
export async function setupPages(){
  const office=useOffice()
  for(const p of pages.filter(p=>office.can(p.permission))) {
    router.addRoute({path:p.path, name:p.title, component:p.component, meta:{group:p.group}})
  }
  router.beforeEach(to=>to.name?true:'/')
  router.afterEach(to=>{
    office.mobile=false
    document.title=String(to.name)+' · 智企云'
    window.scrollTo(0,0)
  })
  await router.replace(router.currentRoute.value.fullPath)
}
