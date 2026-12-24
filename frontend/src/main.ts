import { createApp, defineAsyncComponent } from 'vue'
import { createPinia } from 'pinia'
import {
  ElButton, ElCheckbox, ElDialog, ElDrawer, ElDropdown, ElDropdownItem, ElDropdownMenu,
  ElEmpty, ElForm, ElFormItem, ElIcon, ElInput, ElInputNumber, ElLoading, ElOption,
  ElPagination, ElRadio, ElRadioGroup, ElSelect, ElSwitch, ElTable, ElTableColumn,
  ElTimeline, ElTimelineItem, ElTree
} from 'element-plus'
import 'element-plus/dist/index.css'
import './style.css'
import App from './App.vue'
import { router } from './router'

const app=createApp(App).use(createPinia()).use(router).use(ElLoading)
const components={
  ElButton, ElCheckbox, ElDialog, ElDrawer, ElDropdown, ElDropdownItem, ElDropdownMenu,
  ElEmpty, ElForm, ElFormItem, ElIcon, ElInput, ElInputNumber, ElOption,
  ElPagination, ElRadio, ElRadioGroup, ElSelect, ElSwitch, ElTable, ElTableColumn,
  ElTimeline, ElTimelineItem, ElTree,
  ElDatePicker:defineAsyncComponent(()=>import('element-plus/es/components/date-picker/index.mjs').then(m=>m.ElDatePicker))
}
for(const [name,component] of Object.entries(components)) app.component(name,component)
app.mount('#app')
