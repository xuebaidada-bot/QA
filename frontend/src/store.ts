import { defineStore } from 'pinia'
import { ElMessage } from 'element-plus'
import { computed, ref } from 'vue'

export interface Person {
  id:number; name:string; role:string; roleName:string; job:string; department:string; deptId:number
}
export interface Staff extends Person { active:boolean; username:string }
export interface User extends Person { permissions:string[] }
export interface Department {id:number; name:string; parentId:number|null; members:number}
export interface Notice {id:number; title:string; body:string; category:string; author:string; department:string; createdAt:string; pinned:boolean; seen:number|null}
export type Kind = 'LEAVE'|'EXPENSE'
export type Status = 'APPROVED'|'REJECTED'|'PENDING'
export interface Sheet {
  id:number; applicantId:number; applicant:string; department:string; kind:Kind; status:Status; category:string
  reason:string; amount:number; startDate:string; endDate:string; createdAt:string; reviewerId:number|null
}
export const labels = { LEAVE:'请假申请', EXPENSE:'报销申请', PENDING:'待审批', APPROVED:'已通过', REJECTED:'已驳回', SUBMITTED:'提交申请' }
export const days = (start:string,end:string) => Math.round((Date.parse(end)-Date.parse(start))/86400000)+1
export const summary = (s:Sheet) => s.kind==='LEAVE' ? s.category+' · '+days(s.startDate,s.endDate)+' 天' :
  s.category+' · ¥'+Number(s.amount).toLocaleString('zh-CN',{minimumFractionDigits:2})
export const serial = (s:Sheet) => (s.kind==='LEAVE'?'QJ':'BX')+s.createdAt.slice(0,10).replaceAll('-','')+String(s.id).padStart(4,'0')

export async function api<T=void>(path:string, body?:unknown, method=body===undefined?'GET':'POST'):Promise<T> {
  try {
    const headers:Record<string,string>={'Content-Type':'application/json'}
    if(sessionStorage.token && path!='/login') headers.Authorization='Bearer '+sessionStorage.token
    const res=await fetch('/api'+path,{method,headers,body:JSON.stringify(body)})
    const raw=await res.text()
    const data=raw && res.headers.get('content-type')?.includes('json') ? JSON.parse(raw) : null
    if(!res.ok) {
      if(res.status===401 && path!='/login') signOut()
      throw new Error(data?.message || '服务暂不可用，请稍后重试')
    }
    return data
  } catch(e) {
    ElMessage.error(e instanceof TypeError ? '网络连接失败' : (e as Error).message)
    throw e
  }
}
function signOut(){
  sessionStorage.removeItem('token')
  sessionStorage.manual='1'
  location.replace(location.pathname+'?login')
}
export const useOffice=defineStore('office',()=>{
  const user=ref<User>()
  const forms=ref<Sheet[]>([]), notices=ref<Notice[]>([]), staff=ref<Staff[]>([]), departments=ref<Department[]>([])
  const demo=ref(false), folded=ref(false), mobile=ref(false)
  const selected=ref<Sheet>(), reading=ref<Notice>(), applying=ref<Kind>()
  const can=(permission:string)=>!!user.value?.permissions.includes(permission)
  const mine=computed(()=>forms.value.filter(f=>f.applicantId===user.value?.id))
  const todo=computed(()=>forms.value.filter(f=>f.applicantId!==user.value?.id && f.status==='PENDING'))
  const done=computed(()=>forms.value.filter(f=>f.reviewerId===user.value?.id))
  const unread=computed(()=>notices.value.filter(n=>!n.seen).length)
  let request=0
  async function refresh(){
    const seq=++request
    const results=await Promise.all([api<Sheet[]>('/forms'),api<Notice[]>('/notices'),api<Department[]>('/departments'),
      can('staff:read') ? api<Staff[]>('/employees') : Promise.resolve([])])
    if(seq===request) [forms.value,notices.value,departments.value,staff.value]=results
  }
  async function login(username:string,password:string) {
    const auth=await api<{user:User; token:string}>('/login',{username,password})
    sessionStorage.token=auth.token
    user.value=auth.user
    history.replaceState(null,'',location.pathname)
  }
  async function logout(){
    try{ await api('/logout',{}) }finally{ signOut() }
  }
  async function openNotice(n:Notice) {
    reading.value=n
    if(!n.seen) { await api('/notices/'+n.id+'/read',{}); n.seen=user.value!.id }
  }
  return {user,demo,can,forms,notices,staff,departments,folded,mobile,selected,reading,applying,
    mine,todo,done,unread,refresh,login,logout,openNotice}
})
