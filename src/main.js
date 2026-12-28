import './styles/global.scss'

import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import { ElMessage } from 'element-plus'
import 'element-plus/dist/index.css'

import App from './App.vue'
import router from './router'
import { useAuthSession } from './stores/authSession'

const app = createApp(App)

app.use(router)
app.use(ElementPlus)

app.mount('#app')

window.addEventListener('heritage:unauthorized', () => {
  const { isAuthenticated, signOut } = useAuthSession()
  if (isAuthenticated.value) signOut()
  const current = router.currentRoute.value
  if (current.name !== 'login') {
    ElMessage.warning('登录状态已失效，请重新登录')
    router.push({ name: 'login', query: { redirect: current.fullPath } })
  }
})
