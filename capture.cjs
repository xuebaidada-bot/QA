const {chromium}=require('playwright')
;(async()=>{
const browser=await chromium.launch({executablePath:'/usr/bin/google-chrome'})
const size={width:1440,height:900}
const ctx=await browser.newContext({viewport:size,locale:'zh-CN',timezoneId:'Asia/Shanghai',recordVideo:{dir:'video',size}})
const p=await ctx.newPage()
p.setDefaultTimeout(8000)
p.on('pageerror',e=>console.log(e))
const user={id:1,name:'林知远',role:'ADMIN',roleName:'管理员',job:'行政经理',department:'综合管理部',deptId:1,permissions:['form:read','form:review','form:create','org:read','staff:read','notice:read','notice:write','staff:write','org:write']}
const forms=['陈思雨','许明哲','李佳宁','周亦航','沈悦','宋晨','林知远','林知远','江晓','温宁','陈思雨','李佳宁'].map((applicant,i)=>({id:128-i,applicant,applicantId:applicant===user.name?1:i+2,department:['产品研发部','市场部','财务部','设计部','运营部','产品研发部','综合管理部'][i%7],category:['差旅费','年假','办公费','调休','交通费','事假'][i%6],kind:i%2?'LEAVE':'EXPENSE',reason:['深圳客户现场调研，往返高铁及住宿费用','家庭出行安排','财务部采购装订耗材','周末上线支持调休','客户拜访市内交通费','办理个人事务'][i%6],amount:[1280,0,356,0,86,0][i%6],startDate:'2026-12-28',endDate:'2026-12-29',createdAt:'2026-12-'+(24-Math.floor(i/2))+(i%2?' 09:15':' 10:32'),status:i<7?'PENDING':i===9?'REJECTED':'APPROVED',reviewerId:i>7?1:null}))
const notices=['元旦放假及值班安排','第四季度项目复盘会议通知','关于年度费用报销截止时间的提醒','办公网络例行维护通知','冬季员工健康体检安排'].map((title,i)=>({id:i+1,title,body:title,category:'通知',author:'林知远',department:['综合管理部','产品研发部','财务部','信息技术部','人力资源部'][i],createdAt:'2026-12-'+(24-i)+' 09:00',pinned:i===0,seen:i>2?1:null}))
let events=[{actor:'陈思雨',action:'SUBMITTED',happenedAt:forms[0].createdAt,note:''}]
await p.route('**/api/**',r=>{
const key=new URL(r.request().url()).pathname.slice(5)
if(key.endsWith('decision')){Object.assign(forms[0],{status:'APPROVED',reviewerId:1});events.push({action:'APPROVED',actor:user.name,happenedAt:'2026-12-24 11:08',note:r.request().postDataJSON().note})}
return r.fulfill({json:key.endsWith('events')?events:({config:{demo:true},login:{user,token:'demo'},me:user,forms,notices})[key]||[]})
})
const wait=ms=>p.waitForTimeout(ms), shot=async name=>{await wait(850);await p.screenshot({path:'docs/preview/'+name+'.png'});await wait(1700)}
const click=async l=>{await l.first().hover();await wait(350);await l.first().click()}
const nav=t=>click(p.locator('a[title="'+t+'"]'))
const btn=t=>click(p.locator('td button').filter({hasText:t}))
p.on('console',m=>{if(m.type()==='error')console.log(m.text())})
await p.goto('http://127.0.0.1:4173/',{waitUntil:'networkidle'})
await p.locator('a[title="待我审批"]').first().waitFor()
await shot('dashboard')
await nav('待我审批')
await shot('pending')
await btn('审批')
await wait(1100)
await p.locator('textarea').first().fill('票据已核对，同意报销。')
await shot('review')
await click(p.locator('.decision .el-button--primary'))
await wait(1800)
await nav('审批记录')
await wait(1800)
await btn('详情')
await p.getByText('票据已核对，同意报销。').first().waitFor()
await shot('history')
await ctx.close()
await browser.close()
})().catch(e=>{console.error(e);process.exit(1)})