<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import maskArtwork from '../../assets/images/home-hero-mask.png'
import { ROLE_OPTIONS, useAuthSession } from '../../stores/authSession'

const route = useRoute()
const router = useRouter()
const { signIn, register } = useAuthSession()
const mode = ref(route.query.mode === 'register' ? 'register' : 'login')
const account = ref('')
const password = ref('')
const confirmPassword = ref('')
const selectedRole = ref('visitor')
const remember = ref(false)
const showPassword = ref(false)
const agreed = ref(false)
const submitting = ref(false)

watch(() => route.query.mode, (value) => {
  mode.value = value === 'register' ? 'register' : 'login'
  password.value = ''
  confirmPassword.value = ''
})

function switchMode(value) {
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : undefined
  router.replace({ path: '/login', query: { ...(value === 'register' ? { mode: 'register' } : {}), ...(redirect ? { redirect } : {}) } })
}

function submit() {
  const normalizedAccount = account.value.trim()
  if (!normalizedAccount || password.value.length < 6) return ElMessage.warning('请输入账号，并确保密码不少于 6 位')
  if (mode.value === 'register' && password.value !== confirmPassword.value) return ElMessage.warning('两次输入的密码不一致')
  if (mode.value === 'register' && !agreed.value) return ElMessage.warning('请先阅读并同意用户协议与隐私政策')

  submitting.value = true
  window.setTimeout(() => {
    const result = mode.value === 'login'
      ? signIn({ account: normalizedAccount, password: password.value })
      : register({ account: normalizedAccount, password: password.value, role: selectedRole.value })
    submitting.value = false
    if (!result.ok) return ElMessage.error(result.message)
    ElMessage.success(mode.value === 'login' ? '登录成功' : '注册成功，身份已写入账户')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') ? route.query.redirect : '/home'
    router.push(redirect)
  }, 500)
}
</script>

<template>
  <main class="auth-page">
    <section class="auth-visual" :style="{ backgroundImage: `url(${maskArtwork})` }" aria-label="京剧脸谱文化视觉">
      <div class="auth-visual__veil"></div>
      <div class="visual-copy"><span>进入器物背后的知识网络</span><i></i></div>
    </section>

    <section class="auth-panel">
      <div class="auth-card" :class="{ 'auth-card--register': mode === 'register' }">
        <div class="auth-brand"><span>⬡</span><strong>文遗智识</strong></div>
        <header><h1>{{ mode === 'login' ? '登录文遗智识' : '注册文遗智识' }}</h1><p>{{ mode === 'login' ? '探索文化遗产的智慧与美' : '创建账户，开启文化遗产探索' }}</p></header>

        <form @submit.prevent="submit">
          <div class="input-field"><span>♙</span><input v-model="account" autocomplete="username" placeholder="手机号 / 邮箱 / 用户名" /></div>
          <div class="input-field"><span>♧</span><input v-model="password" :type="showPassword ? 'text' : 'password'" :autocomplete="mode === 'login' ? 'current-password' : 'new-password'" placeholder="密码（不少于 6 位）" /><button type="button" :aria-label="showPassword ? '隐藏密码' : '显示密码'" @click="showPassword = !showPassword">{{ showPassword ? '◉' : '◌' }}</button></div>
          <div v-if="mode === 'register'" class="input-field"><span>✓</span><input v-model="confirmPassword" :type="showPassword ? 'text' : 'password'" autocomplete="new-password" placeholder="确认密码" /></div>

          <section v-if="mode === 'register'" class="role-section">
            <div><h2>选择身份</h2><span>注册后不可更改</span></div>
            <div class="role-options" role="radiogroup" aria-label="注册身份">
              <button v-for="role in ROLE_OPTIONS" :key="role.id" type="button" role="radio" :aria-checked="selectedRole === role.id" :class="{ active: selectedRole === role.id }" @click="selectedRole = role.id"><b>{{ role.icon }}</b><strong>{{ role.label }}</strong><small>{{ role.description }}</small><i>✓</i></button>
            </div>
          </section>

          <div v-if="mode === 'login'" class="login-options"><label><input v-model="remember" type="checkbox" />记住我</label><button type="button" @click="ElMessage.info('密码找回功能将在后端接入后开放')">忘记密码？</button></div>
          <label v-else class="agreement"><input v-model="agreed" type="checkbox" />我已阅读并同意《用户协议》与《隐私政策》</label>

          <button class="submit-button" type="submit" :disabled="submitting">{{ submitting ? '请稍候…' : mode === 'login' ? '登录' : '立即注册' }}</button>
        </form>

        <div class="divider"><span>或</span></div>
        <p class="switch-tip">{{ mode === 'login' ? '还没有账号？' : '已经拥有账号？' }}<button type="button" @click="switchMode(mode === 'login' ? 'register' : 'login')">{{ mode === 'login' ? '立即注册' : '返回登录' }}</button></p>
      </div>
    </section>
  </main>
</template>

<style scoped>
.auth-page{position:relative;min-height:calc(100vh - 78px);margin-top:-78px;display:grid;grid-template-columns:54% 46%;overflow:hidden;color:#ded5ca;background:#050606}.auth-visual{position:relative;min-height:100vh;background-repeat:no-repeat;background-size:cover;background-position:26% 50%}.auth-visual__veil{position:absolute;inset:0;background:linear-gradient(90deg,rgba(0,0,0,.15),rgba(0,0,0,.06) 60%,#050606 100%),linear-gradient(180deg,rgba(0,0,0,.06),rgba(0,0,0,.06) 65%,rgba(0,0,0,.78))}.visual-copy{position:absolute;left:7%;bottom:9%;z-index:1;color:#d5ae72;font-family:'STSong','SimSun',serif;font-size:20px;letter-spacing:.08em}.visual-copy i{width:52px;height:2px;margin-top:22px;display:block;background:#d1a964}.auth-panel{position:relative;display:grid;place-items:center;padding:110px 6vw 40px 1.5vw}.auth-card{width:min(100%,570px);padding:40px 48px 35px;background:radial-gradient(circle at 80% 15%,rgba(126,91,48,.05),transparent 35%),linear-gradient(145deg,rgba(28,29,28,.97),rgba(14,15,15,.98));border:1px solid rgba(255,255,255,.16);border-radius:12px;box-shadow:0 24px 70px rgba(0,0,0,.45),inset 0 1px rgba(255,255,255,.025)}.auth-card--register{padding-block:28px}.auth-brand{display:flex;align-items:center;justify-content:center;gap:11px;color:#d5aa6b}.auth-brand span{font-size:34px}.auth-brand strong{font-family:'STSong','SimSun',serif;font-size:25px;font-weight:500;letter-spacing:.08em}.auth-card header{text-align:center}.auth-card h1{margin:25px 0 8px;color:#ddd1c2;font-family:'STSong','SimSun',serif;font-size:33px;font-weight:400;letter-spacing:.09em}.auth-card header p{margin:0 0 28px;color:rgba(225,217,207,.48);font-size:14px}.input-field{height:60px;margin-top:14px;display:flex;align-items:center;background:rgba(9,10,10,.66);border:1px solid rgba(255,255,255,.13);border-radius:8px;transition:.25s}.input-field:focus-within{border-color:rgba(211,170,105,.65);box-shadow:0 0 0 3px rgba(211,170,105,.055)}.input-field>span{width:58px;text-align:center;color:#a8a59f;font-size:22px}.input-field input{min-width:0;height:100%;flex:1;color:#e6ded3;background:transparent;border:0;outline:0;font:inherit}.input-field input::placeholder{color:rgba(224,218,209,.39)}.input-field button{width:52px;color:#aaa69f;background:transparent;border:0;font-size:19px;cursor:pointer}.login-options{margin:20px 0 22px;display:flex;align-items:center;justify-content:space-between;color:#c9c0b3;font-size:13px}.login-options label,.agreement{display:flex;align-items:center;gap:8px}.login-options input,.agreement input{accent-color:#cba464}.login-options button{color:#d4a966;background:transparent;border:0;cursor:pointer}.submit-button{width:100%;height:55px;color:#1b140c;background:linear-gradient(105deg,#d0aa73,#e5c99d);border:1px solid #e0be88;border-radius:8px;font-size:16px;font-weight:600;cursor:pointer;transition:.25s}.submit-button:hover{color:#ead5b3;background:#12100d;box-shadow:inset 0 0 0 1px rgba(215,174,112,.55);transform:translateY(-2px)}.submit-button:disabled{opacity:.6;cursor:wait}.divider{position:relative;margin:27px 0 18px;text-align:center;color:rgba(224,217,207,.45);font-size:12px}.divider::before{position:absolute;top:50%;right:0;left:0;height:1px;background:rgba(255,255,255,.08);content:''}.divider span{position:relative;padding:0 15px;background:#111212}.switch-tip{margin:0;text-align:center;color:rgba(225,218,208,.49);font-size:13px}.switch-tip button{margin-left:8px;color:#d7ad6c;background:transparent;border:0;cursor:pointer}.role-section{margin-top:20px}.role-section>div:first-child{display:flex;align-items:center;gap:10px}.role-section h2{margin:0;color:#d9cfc1;font-size:14px;font-weight:500}.role-section>div:first-child span{color:#c89754;font-size:11px}.role-options{margin-top:10px;display:grid;grid-template-columns:repeat(3,1fr);gap:10px}.role-options button{position:relative;height:112px;display:flex;align-items:center;flex-direction:column;justify-content:center;color:#d8d0c5;background:rgba(8,9,9,.46);border:1px solid rgba(255,255,255,.12);border-radius:8px;cursor:pointer;transition:.24s}.role-options button>b{color:#cda260;font-size:27px;font-weight:400}.role-options button>strong{margin-top:6px;font-size:13px;font-weight:500}.role-options button>small{margin-top:6px;color:rgba(223,216,206,.4);font-size:10px}.role-options button>i{position:absolute;top:7px;right:8px;color:#d6ab6a;font-style:normal;opacity:0}.role-options button:hover,.role-options button.active{color:#e5c590;background:rgba(171,120,55,.09);border-color:rgba(211,168,102,.68);transform:translateY(-2px)}.role-options button.active>i{opacity:1}.agreement{margin:18px 0;color:rgba(224,217,207,.55);font-size:11px}
@media(max-width:1000px){.auth-page{grid-template-columns:1fr}.auth-visual{position:absolute;inset:0;opacity:.28}.auth-visual__veil{background:rgba(0,0,0,.65)}.visual-copy{display:none}.auth-panel{padding:100px 22px 45px}.auth-card{backdrop-filter:blur(13px)}}
@media(max-width:620px){.auth-page{margin-top:-68px}.auth-panel{padding-top:82px}.auth-card{padding:28px 20px}.auth-card h1{font-size:28px}.role-options{grid-template-columns:1fr}.role-options button{height:72px;display:grid;grid-template-columns:42px 1fr;grid-template-rows:1fr 1fr;text-align:left}.role-options button>b{grid-row:1/3}.role-options button>strong{align-self:end}.role-options button>small{align-self:start}.auth-card--register{margin-bottom:25px}}
</style>
