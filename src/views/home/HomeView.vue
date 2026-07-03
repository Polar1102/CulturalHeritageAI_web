<script setup>
import { useRouter } from 'vue-router'
import heroBackground from '../../assets/images/home-hero-mask.png'

const router = useRouter()
</script>

<template>
  <main class="heritage-home" :style="{ backgroundImage: `url(${heroBackground})` }">
    <div class="heritage-home__shade" aria-hidden="true"></div>

    <section class="heritage-home__content" aria-labelledby="home-title">
      <h1 id="home-title">让器物被重新读懂</h1>
      <p>上传一张图，识别瓷器、刺绣与脸谱背后的工艺、年代与文化寓意</p>

      <div class="heritage-home__actions">
        <button class="hero-button hero-button--primary" type="button" @click="router.push('/ai-generate')">
          <span>开始识读</span>
          <svg viewBox="0 0 12 20" aria-hidden="true"><path d="m2 2 7 8-7 8" /></svg>
        </button>
        <button class="hero-button hero-button--secondary" type="button" @click="router.push('/gallery')">
          <span>进入广场</span>
          <svg viewBox="0 0 12 20" aria-hidden="true"><path d="m2 2 7 8-7 8" /></svg>
        </button>
      </div>
    </section>
  </main>
</template>

<style scoped>
.heritage-home {
  position: relative;
  min-height: 100vh;
  margin-top: -78px;
  overflow: hidden;
  color: #e8dcc6;
  background-color: #030303;
  background-repeat: no-repeat;
  background-position: center center;
  background-size: cover;
}

.heritage-home__shade {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    linear-gradient(90deg, rgba(0,0,0,.1) 0%, transparent 39%, rgba(0,0,0,.08) 60%, rgba(0,0,0,.2) 100%),
    linear-gradient(180deg, rgba(0,0,0,.12), transparent 30%, rgba(0,0,0,.12));
}

.heritage-home__content {
  position: absolute;
  z-index: 1;
  top: 40.5%;
  left: 52.15%;
  width: min(44%, 690px);
  animation: content-arrive .9s cubic-bezier(.2,.8,.2,1) both;
}

.heritage-home h1 {
  margin: 0;
  color: #dfd0b7;
  font-family: 'STSong', 'SimSun', 'Songti SC', serif;
  font-size: clamp(48px, 4vw, 66px);
  font-weight: 400;
  line-height: 1.22;
  letter-spacing: .045em;
  white-space: nowrap;
  text-shadow: 0 3px 22px rgba(0,0,0,.78);
}

.heritage-home p {
  margin: 33px 0 0;
  color: rgba(209, 204, 197, .66);
  font-size: clamp(15px, 1.23vw, 20px);
  font-weight: 300;
  line-height: 1.75;
  letter-spacing: .025em;
  white-space: nowrap;
  text-shadow: 0 2px 12px rgba(0,0,0,.95);
}

.heritage-home__actions {
  margin-top: 61px;
  display: flex;
  align-items: center;
  gap: 25px;
}

.hero-button {
  position: relative;
  width: 202px;
  height: 66px;
  padding: 0 39px 0 47px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  overflow: hidden;
  border-radius: 8px;
  font-family: inherit;
  font-size: 19px;
  letter-spacing: .04em;
  cursor: pointer;
  isolation: isolate;
  transition:
    color .3s ease,
    background-color .3s ease,
    border-color .3s ease,
    box-shadow .35s ease,
    transform .3s cubic-bezier(.2,.8,.2,1);
}

.hero-button::before {
  content: '';
  position: absolute;
  z-index: -1;
  inset: -1px;
  background: linear-gradient(115deg, transparent 22%, rgba(255,255,255,.42) 45%, transparent 67%);
  transform: translateX(-135%);
  transition: transform .65s ease;
}

.hero-button svg {
  width: 10px;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.9;
  transition: transform .3s cubic-bezier(.2,.8,.2,1);
}

.hero-button--primary {
  color: #18140f;
  background: linear-gradient(115deg, #d1b27c, #ead8b8);
  border: 1px solid #d7bd8e;
  box-shadow: inset 0 1px 0 rgba(255,255,255,.35), 0 8px 24px rgba(0,0,0,.18);
}

.hero-button--primary:hover {
  color: #f0dcb8;
  background: rgba(12,11,9,.88);
  border-color: #c8aa78;
  box-shadow: 0 0 0 1px rgba(212,180,126,.08), 0 12px 32px rgba(0,0,0,.42), inset 0 0 18px rgba(212,180,126,.07);
  transform: translateY(-4px);
}

.hero-button--secondary {
  color: #e2dfda;
  background: rgba(12,12,12,.38);
  border: 1px solid rgba(210,210,210,.31);
  box-shadow: inset 0 0 20px rgba(255,255,255,.015);
  backdrop-filter: blur(5px);
}

.hero-button--secondary:hover {
  color: #17130e;
  background: #ddc499;
  border-color: #e5cfa9;
  box-shadow: 0 12px 30px rgba(0,0,0,.35), 0 0 22px rgba(215,189,143,.16);
  transform: translateY(-4px);
}

.hero-button:hover::before { transform: translateX(135%); }
.hero-button:hover svg { transform: translateX(5px); }
.hero-button:active { transform: translateY(-1px) scale(.97); }

@keyframes content-arrive {
  from { opacity: 0; transform: translateY(18px); }
  to { opacity: 1; transform: translateY(0); }
}

@media (max-width: 1200px) {
  .heritage-home__content { left: 50%; width: 47%; }
  .heritage-home h1 { font-size: clamp(42px, 4.6vw, 58px); }
  .heritage-home p { font-size: 15px; white-space: normal; }
  .heritage-home__actions { margin-top: 45px; }
  .hero-button { width: 180px; height: 60px; padding-inline: 34px; font-size: 17px; }
}

@media (max-width: 760px) {
  .heritage-home { margin-top: -68px; background-position: 36% center; }
  .heritage-home__shade { background: linear-gradient(180deg, rgba(0,0,0,.08), rgba(0,0,0,.62) 48%, rgba(0,0,0,.88)); }
  .heritage-home__content { inset: auto 24px 9%; width: auto; }
  .heritage-home h1 { font-size: clamp(36px, 9.5vw, 50px); white-space: normal; }
  .heritage-home p { margin-top: 20px; font-size: 15px; }
  .heritage-home__actions { margin-top: 32px; gap: 13px; }
  .hero-button { width: min(45vw, 180px); height: 56px; padding: 0 25px; font-size: 16px; }
}

@media (max-width: 420px) {
  .heritage-home__actions { align-items: stretch; flex-direction: column; }
  .hero-button { width: 100%; }
}

@media (prefers-reduced-motion: reduce) {
  .heritage-home__content { animation: none; }
  .hero-button, .hero-button::before, .hero-button svg { transition: none; }
}
</style>
