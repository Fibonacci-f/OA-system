import './assets/main.css'
import './assets/theme.css'
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import axios from 'axios'

import App from './App.vue'
import router from './router'
import { usePermissionStore } from './stores/permission'

// 配置axios默认设置
axios.defaults.withCredentials = true  // 支持跨域发送凭证
axios.defaults.timeout = 10000         // 设置超时时间

const app = createApp(App)

// 注册Element Plus图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus)

// 按钮级权限指令：无权限时从 DOM 中移除元素
app.directive('permission', {
  mounted(el, binding) {
    const store = usePermissionStore()
    if (!store.hasPermission(binding.value)) {
      el.parentNode && el.parentNode.removeChild(el)
    }
  }
})

app.mount('#app')
