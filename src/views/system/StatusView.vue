<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const props = defineProps({
  status: { type: Number, required: true },
})
const route = useRoute()
const router = useRouter()
const copy = computed(() =>
  props.status === 403
    ? { title: '无权访问', text: '当前身份没有访问此页面的权限。', action: '返回个人中心' }
    : { title: '页面未找到', text: '你访问的地址不存在或已经失效。', action: '返回首页' },
)

function goBack() {
  if (props.status === 403 && route.query.from) router.push('/profile')
  else router.push('/home')
}
</script>

<template>
  <main class="status-page">
    <section>
      <span>{{ status }}</span>
      <h1>{{ copy.title }}</h1>
      <p>{{ copy.text }}</p>
      <button type="button" @click="goBack">{{ copy.action }} →</button>
    </section>
  </main>
</template>

<style scoped>
.status-page{min-height:calc(100vh - 78px);display:grid;place-items:center;padding:32px;color:#ded5c8;background:radial-gradient(circle at 50% 35%,rgba(152,105,52,.12),transparent 32%),#070808}.status-page section{text-align:center}.status-page span{display:block;color:rgba(213,174,111,.25);font:700 clamp(90px,17vw,220px)/.85 Georgia,serif}.status-page h1{margin:25px 0 10px;color:#dfc394;font:400 38px/1.2 'STSong','SimSun',serif;letter-spacing:.12em}.status-page p{color:rgba(226,219,209,.5)}.status-page button{height:46px;margin-top:24px;padding:0 24px;color:#17120c;background:#d8b77f;border:0;border-radius:7px;cursor:pointer}
@media(max-width:760px){.status-page{min-height:calc(100vh - 68px)}}
</style>
