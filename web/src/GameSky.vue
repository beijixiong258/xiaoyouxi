<script setup lang="ts">
defineProps<{ night: boolean; rain: boolean }>()
const clouds = [
  { x: -3, y: 15, size: 20, speed: 46 },
  { x: 74, y: 10, size: 16, speed: 40 },
  { x: 38, y: 26, size: 9, speed: 32 },
  { x: 93, y: 37, size: 11, speed: 39 },
  { x: 17, y: 46, size: 8, speed: 34 }
]
const skyline = Array.from({ length: 45 }, (_, i) => ({
  x: i * 33, w: 23 + (i * 11) % 36, height: 32 + (i * 57 + i * i * 3) % 92
}))
</script>

<template>
  <div class="xy-sky" :class="{ 'at-night': night, raining: rain }" aria-hidden="true">
    <div v-if="night && !rain" class="xy-stars"></div>
    <svg v-for="cloud in clouds" :key="cloud.x" class="xy-cloud" viewBox="0 0 76 22"
      :style="{ left: cloud.x + '%', top: cloud.y + '%', width: cloud.size + 'vw', animationDuration: cloud.speed + 's' }" shape-rendering="crispEdges">
      <path fill="currentColor" d="M0 18h6v-4h8V9h8V5h5V0h17v4h6v5h8v5h9v4h9v4H0Z"/>
      <path d="M0 18h16v-3h9v3h23v-3h10v3h18v4H0Z" fill="var(--cloud-shadow)"/>
    </svg>
    <svg class="xy-skyline" viewBox="0 0 1440 210" preserveAspectRatio="none" shape-rendering="crispEdges">
      <g fill="currentColor">
        <g v-for="(block, i) in skyline" :key="block.x" :transform="'translate('+block.x+' '+(164-block.height)+')'">
          <rect :width="block.w" :height="block.height"/>
          <rect v-if="i%3" x="4" y="-7" width="12" height="7"/>
          <rect v-if="i%5===0" x="10" y="-18" width="2" height="18"/>
          <rect v-for="j in 3" :key="j" :x="j*6" y="9" width="3" height="6" fill="var(--window)"/>
        </g>
        <rect y="151" width="1440" height="59"/>
      </g>
      <g fill="var(--trees)">
        <path v-for="index in 38" :key="index" :transform="'translate('+(index*40-76)+' '+(124+(index*23)%44)+')'"
          d="M0 95V20h7V10h9V5h11V0h18v6h10v11h8v78Z"/>
      </g>
    </svg>
    <div v-if="rain" class="xy-showers"></div>
  </div>
</template>

<style scoped>
.xy-sky {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
  --window: #e8fbf1;
  --trees: #83cbb9;
  --skyline: #a2dcd6;
  --cloud-shadow: #d9f3f4;
  background: linear-gradient(#98d9ef, #cef1f3 46%, #e1f6e6 85%);
}
.xy-sky.raining {
  --trees: #7caeab;
  --skyline: #9dbdc7;
  --cloud-shadow: #c2d9e4;
  background: linear-gradient(#88abc3, #cee3e9 52%, #cfebe5);
}
.xy-sky.at-night {
  --window: #ebbc69;
  --trees: #33465f;
  --skyline: #455e7a;
  --cloud-shadow: #7785aa;
  background: linear-gradient(#1e355b, #465889 55%, #ac94aa);
}
.xy-cloud {
  position: absolute;
  color: white;
  opacity: .78;
  animation: xy-drift 30s ease-in-out infinite alternate;
}
.at-night .xy-cloud { color: #848fbc; opacity: .3 }
.xy-skyline { position: absolute; bottom: -1px; width: 100%; height: 23%; color: var(--skyline); opacity: .72 }
.xy-stars, .xy-showers {
  position: absolute;
  inset: -100px;
  background-image: radial-gradient(#ffedc2 1.5px, transparent 1.7px), radial-gradient(#c9faff 1.2px, transparent 1.3px);
  background-size: 130px 92px, 192px 151px;
  background-position: 10px 5px, 49px 22px;
}
.xy-showers {
  transform: skew(-12deg);
  background-image: linear-gradient(90deg, #effaff88 2px, transparent 2px);
  background-size: 31px 44px;
  mask-image: repeating-linear-gradient(35deg, black 0 7px, transparent 7px 37px);
  animation: xy-shower .6s linear infinite;
}
@keyframes xy-drift { to { transform: translateX(6vw) } }
@keyframes xy-shower { to { transform: skew(-12deg) translateY(90px) } }
@media (prefers-reduced-motion: reduce) {
  .xy-cloud, .xy-showers { animation: none }
}
</style>
