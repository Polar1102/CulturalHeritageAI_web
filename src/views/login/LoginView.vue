<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import tieDyeImage from '../../assets/images/tie-dye-demo.png'
import { useAuthSession } from '../../stores/authSession'

const route = useRoute()
const router = useRouter()
const { signIn } = useAuthSession()
const mode = ref(route.query.mode === 'register' ? 'register' : 'login')
const account = ref('')
const password = ref('')
const confirmPassword = ref('')
const remember = ref(false)
const showPassword = ref(false)
const agreed = ref(true)
const submitting = ref(false)

watch(() => route.query.mode, value => { mode.value = value === 'register' ? 'register' : 'login' })

function switchMode(value) {
  mode.value = value
  router.replace({ path: '/login', query: value === 'register' ? { mode: 'register' } : {} })
}

function submit() {
  if (!account.value.trim() || password.value.length < 6) {
    ElMessage.warning('请输入账号，并确保密码不少于 6 位')
    return
  }
  if (mode.value === 'register' && password.value !== confirmPassword.value) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  if (!agreed.value) {
    ElMessage.warning('请先阅读并同意用户协议与隐私政策')
    return
  }
  submitting.value = true
  // TODO(API)：接入真实登录/注册接口与 token 存储。
  window.setTimeout(() => {
    submitting.value = false
    signIn()
    ElMessage.success(mode.value === 'login' ? '演示登录成功' : '演示注册成功')
    router.push('/home')
  }, 650)
}

function socialLogin(name) { ElMessage.info(`${name} 登录为演示入口，尚未接入 OAuth`) }
</script>

<template>
  <main class="auth-page">
    <section class="brand-visual" :style="{ backgroundImage: `url(${tieDyeImage})` }">
      <div class="visual-shade"></div>
      <div class="brand-message">
        <span>CRAFT · CULTURE · GENERATIVE AI</span>
        <h1>让传统工艺<br />在 AI 时代焕发新生</h1>
        <i></i>
        <p>扎染图案生成与协同设计系统<br />连接灵感、技术与匠心的设计平台</p>
        <button @click="router.push('/home')">了解更多 <b>→</b></button>
      </div>
      <div class="brand-values"><span>◇ 匠心传承</span><i></i><span>✦ AI 创新</span><i></i><span>♧ 协同共创</span></div>
    </section>

    <section class="auth-area">
      <div class="auth-card">
        <div class="auth-tabs">
          <button :class="{ active: mode === 'login' }" @click="switchMode('login')">登录</button>
          <button :class="{ active: mode === 'register' }" @click="switchMode('register')">注册</button>
        </div>
        <div class="auth-intro">
          <span>{{ mode === 'login' ? 'WELCOME BACK' : 'JOIN DYE AI' }}</span>
          <h2>{{ mode === 'login' ? '欢迎回来' : '创建你的创作账户' }}</h2>
          <p>{{ mode === 'login' ? '继续探索属于你的扎染灵感' : '从一块白布开始，创造无限可能' }}</p>
        </div>
        <form @submit.prevent="submit">
          <label>账号</label>
          <div class="input-box"><span>♙</span><input v-model="account" autocomplete="username" placeholder="请输入手机号 / 邮箱 / 用户名" /></div>
          <label>密码</label>
          <div class="input-box"><span>♧</span><input v-model="password" :type="showPassword ? 'text' : 'password'" autocomplete="current-password" placeholder="请输入不少于 6 位的密码" /><button type="button" @click="showPassword = !showPassword">{{ showPassword ? '隐藏' : '显示' }}</button></div>
          <template v-if="mode === 'register'">
            <label>确认密码</label>
            <div class="input-box"><span>✓</span><input v-model="confirmPassword" :type="showPassword ? 'text' : 'password'" autocomplete="new-password" placeholder="请再次输入密码" /></div>
          </template>
          <div class="form-options">
            <label><input v-model="remember" type="checkbox" />{{ mode === 'login' ? '记住我' : '订阅创作灵感周报' }}</label>
            <button type="button" @click="ElMessage.info('密码找回流程待接入')">忘记密码？</button>
          </div>
          <button class="submit-button" :disabled="submitting">{{ submitting ? '请稍候…' : (mode === 'login' ? '登录' : '立即注册') }}</button>
        </form>
        <p class="switch-tip">{{ mode === 'login' ? '还没有账号？' : '已经拥有账号？' }} <button @click="switchMode(mode === 'login' ? 'register' : 'login')">{{ mode === 'login' ? '立即注册' : '返回登录' }}</button></p>
        <div class="divider"><span>或通过以下方式继续</span></div>
        <div class="social-login">
          <button title="微信" @click="socialLogin('微信')">微</button><button title="QQ" @click="socialLogin('QQ')">Q</button><button title="Google" @click="socialLogin('Google')">G</button><button title="Apple" @click="socialLogin('Apple')">●</button>
        </div>
        <label class="agreement"><input v-model="agreed" type="checkbox" />登录即表示同意 <button>《用户协议》</button> 与 <button>《隐私政策》</button></label>
      </div>
    </section>
    <footer>© 2026 DYE AI · 演示环境 <span>用户协议</span><span>隐私政策</span><span>帮助中心</span></footer>
  </main>
</template>

<style scoped>
.auth-page { position:relative;min-height:calc(100vh - 86px);display:grid;grid-template-columns:56% 44%;overflow:hidden;background:#f5f8fc;color:#102042; }
.brand-visual { position:absolute;inset:0 auto 0 0;width:78%;min-height:830px;background-size:cover;background-position:35% 50%;-webkit-mask-image:linear-gradient(90deg,#000 0%,#000 42%,rgba(0,0,0,.96) 53%,rgba(0,0,0,.72) 67%,rgba(0,0,0,.38) 79%,rgba(0,0,0,.1) 91%,transparent 100%);mask-image:linear-gradient(90deg,#000 0%,#000 42%,rgba(0,0,0,.96) 53%,rgba(0,0,0,.72) 67%,rgba(0,0,0,.38) 79%,rgba(0,0,0,.1) 91%,transparent 100%); }
.visual-shade { position:absolute;inset:0;background:linear-gradient(90deg,rgba(2,22,57,.94) 0%,rgba(3,27,66,.78) 34%,rgba(4,31,73,.52) 56%,rgba(22,50,88,.22) 74%,rgba(245,248,252,.04) 92%,transparent 100%); }
.brand-message { position:absolute;z-index:2;left:clamp(50px,6vw,110px);top:50%;color:#fff;transform:translateY(-58%); }
.brand-message>span { color:#9fc8ef;font-size:11px;font-weight:700;letter-spacing:2.5px; }.brand-message h1 { margin:18px 0 28px;font-family:'STSong','SimSun',serif;font-size:clamp(42px,4vw,66px);font-weight:600;line-height:1.35;letter-spacing:3px; }.brand-message i { width:108px;height:3px;display:block;background:#4f98ef; }.brand-message p { margin:30px 0;color:#e9f2ff;font-size:18px;line-height:1.8;letter-spacing:1px; }.brand-message button { min-width:150px;height:50px;padding:0 24px;display:flex;align-items:center;justify-content:space-between;color:#fff;background:rgba(255,255,255,.05);border:1px solid rgba(255,255,255,.72);border-radius:8px;font-size:15px;cursor:pointer;transition:.25s; }.brand-message button:hover { color:#102b5c;background:#fff;transform:translateY(-3px); }.brand-message b { font-size:20px; }
.brand-values { position:absolute;z-index:2;left:clamp(50px,6vw,110px);bottom:56px;display:flex;align-items:center;gap:25px;color:#edf5ff;font-size:14px; }.brand-values i { width:1px;height:22px;background:rgba(255,255,255,.4); }
.auth-area { position:relative;z-index:3;grid-column:2;display:grid;place-items:center;padding:48px 7vw 86px 2vw; }
.auth-card { width:min(100%,560px);padding:38px 54px 34px;background:rgba(255,255,255,.96);border:1px solid rgba(218,225,235,.9);border-radius:18px;box-shadow:0 25px 65px rgba(18,43,76,.15);backdrop-filter:blur(18px); }
.auth-tabs { height:55px;display:grid;grid-template-columns:1fr 1fr;border-bottom:1px solid #dbe2eb; }.auth-tabs button { position:relative;color:#7c889a;background:none;border:0;font-size:23px;font-weight:650;cursor:pointer; }.auth-tabs button::after { content:'';position:absolute;left:50%;bottom:-1px;width:0;height:3px;background:#0d3474;transform:translateX(-50%);transition:.28s; }.auth-tabs button.active { color:#0d3474; }.auth-tabs button.active::after { width:62%; }
.auth-intro { margin:24px 0 22px; }.auth-intro span { color:#6687a9;font-size:9px;font-weight:700;letter-spacing:1.8px; }.auth-intro h2 { margin:5px 0 2px;font-size:22px; }.auth-intro p { margin:0;color:#8a94a3;font-size:12px; }
form>label { margin:16px 0 8px;display:block;font-size:13px;font-weight:650; }.input-box { height:55px;display:flex;align-items:center;border:1px solid #d8e0e9;border-radius:8px;transition:.25s; }.input-box:focus-within { border-color:#3575aa;box-shadow:0 0 0 3px rgba(53,117,170,.1); }.input-box>span { width:52px;text-align:center;color:#173b74;font-size:18px; }.input-box input { min-width:0;flex:1;height:100%;border:0;outline:0;font:inherit; }.input-box button { padding:0 15px;color:#718099;background:none;border:0;cursor:pointer; }
.form-options { margin:17px 0;display:flex;align-items:center;justify-content:space-between;color:#5f6d82;font-size:12px; }.form-options label { display:flex;align-items:center;gap:7px; }.form-options button,.switch-tip button,.agreement button { padding:0;color:#215b9a;background:none;border:0;cursor:pointer; }
.submit-button { width:100%;height:55px;color:#fff;background:linear-gradient(90deg,#081d51,#173f86);border:0;border-radius:8px;font-size:16px;font-weight:650;cursor:pointer;box-shadow:0 10px 24px rgba(13,45,99,.16);transition:.25s; }.submit-button:hover { filter:brightness(1.2);transform:translateY(-2px); }.submit-button:disabled { opacity:.7;cursor:wait; }
.switch-tip { margin:18px 0;text-align:center;color:#7b8798;font-size:12px; }.divider { position:relative;margin:24px 0;text-align:center;color:#929cab;font-size:11px; }.divider::before { content:'';position:absolute;left:0;right:0;top:50%;height:1px;background:#e3e7ed; }.divider span { position:relative;padding:0 14px;background:#fff; }
.social-login { display:flex;justify-content:center;gap:30px; }.social-login button { width:48px;height:48px;color:#174b8f;background:#fff;border:1px solid #dbe2e9;border-radius:50%;font-size:17px;font-weight:700;cursor:pointer;transition:.25s; }.social-login button:hover { color:#fff;background:#2d70a6;transform:translateY(-4px);box-shadow:0 8px 18px rgba(37,96,145,.18); }
.agreement { margin-top:25px;padding-top:19px;display:flex;align-items:center;justify-content:center;color:#7d8999;border-top:1px solid #e6e9ee;font-size:10px; }.agreement input { margin-right:7px; }
.auth-page>footer { position:absolute;z-index:4;left:0;right:0;bottom:0;height:52px;display:flex;align-items:center;justify-content:center;gap:34px;color:#798598;background:rgba(255,255,255,.9);font-size:11px;backdrop-filter:blur(8px); }
@media(max-width:1000px){.auth-page{grid-template-columns:1fr}.brand-visual{position:absolute;inset:0;width:100%;min-height:100%;opacity:.24;-webkit-mask-image:none;mask-image:none}.visual-shade{background:linear-gradient(rgba(245,248,252,.55),#f5f8fc)}.brand-message,.brand-values{display:none}.auth-area{grid-column:1;padding:45px 18px 90px}.auth-card{padding-inline:38px}}
@media(max-width:560px){.auth-card{padding:28px 22px}.auth-page>footer{gap:14px}.auth-page>footer span:last-child{display:none}}
</style>
