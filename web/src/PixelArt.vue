<script setup lang="ts">
import { computed } from 'vue'

// 小图标直接用像素格绘制。相同颜色合并成一条路径，保持整数缩放时的锐利边缘。
const props = defineProps<{ name: string; color?: string }>()
const colors: Record<string, string> = {
  k: '#443338', d: '#94543c', b: '#cd8653', t: '#f0b97a', f: '#fff7d9',
  y: '#ffd24f', o: '#f19a3b', w: '#ffffff', r: '#e06052', p: '#ff9b87',
  a: '#74ccdc', h: '#baf6f2', n: '#446381', u: '#6087ba', v: '#a890df',
  l: '#d3c5f5', m: '#67c49c', g: '#498576', s: '#ecb088', x: '#ffdbad'
}
const tiles: Record<string, string[]> = {
  house: [
    '..........kkk...', '.......kk.krk...', '......kppkkrk...', '.....kprrpkpk...',
    '....kprrrrppk...', '...kprrrrrppkk..', '..kprrrdddrrrpk.', '.krdddkffkdddrk.',
    '.kkkkkkyykkkkkk.', '..kfttkookttfk..', '..kffkkkkkkffk..', '..kffkdhhkfftk..',
    '..ktfkdhakfttk..', '..kttkdaakttbk..', '.kkkkkkkkkkkkkk.', '................'
  ],
  person: [
    '.....kkkkkk.....', '...kkbbbbbdkk...', '..kbbttbbbdbdk..', '..kbtbbbbbdddk..',
    '.kbbbbbbbdddddk.', '.kbbdbddbdddddk.', '.kddxkxxkdxxddk.', '..kdxxxxxxxxdk..',
    '.kxkxxkxxkxxkxk.', '.kskxpkxxkpxksk.', '..kkxxxxxxxxkk..', '....ksxxxxsk....',
    '...kccksskcck...', '..kccckffkccck..', '..kccckcckccck..', '..kkkkkkkkkkkk..'
  ],
  desk: [
    '................', '..kkkkkkkkkkkk..', '.knnnnnnnnnnnnk.', '.knwhhaaaaaaank.',
    '.knhhhaaaaauunk.', '.knhaaaaaauuunk.', '.knaaaaaauuuunk.', '.knnnnnnnnnnynk.',
    '..kkkkknnkkkkk..', '......knnk......', '....kkknnkkk....', '.kkkkkkkkkkkkkk.',
    'kttttttttttttttk', 'kbbbbbbbbbbbbbbk', '.kkk........kkk.', '................'
  ],
  bed: [
    '................', '............kk..', '...........kvk..', '...kk......kk...',
    '....k...........', '...kk...........', '...k.......kk...', '.kk.kkkkkkkkvk..',
    '.kbkwwffklllvk..', '.ktkfffklvvvvkk.', '.ktkkkkkkkkkbtk.',
    '.ktttttttttttbk.', '.kbbbbbbbbbbbbk.', '.kkk........kkk.', '..kk........kk..','................'
  ],
  roam: [
    '................', '....kkk...kk....', '...kmmmkkkmk....', '...kgmmmkmkgk...',
    '....kggmkmggk...', '....kkkkgkkk....', '......kggk......', '....kkkggkkk....',
    '...krpppppprk...', '...krrrrrrrrk...', '....krrrrrrk....', '....krkkkkrk....',
    '...kbbbkkbbbk...', '..kbbbdkkdbbbk..', '..kkkkk..kkkkk..', '................'
  ],
  wave: [
    '......kk........', '...kkkxxkkk..o..', '...kxkxxkxk....o', '...kxkxxkxkkk...',
    '.kkkxkxxkxkxk...', 'kxxkxkxxkxkxk...', 'kxxkxxxxxxxk....', '.ksxxxxxxxxk..o.',
    '.kxxxxxxxxxk...o', '..ksxxxxxxsk....', '...ksxxxxsk.....', '....ksssssk.....',
    '...kkkkkkkk.....', '...kahhaak......', '...kuuuunk......', '...kkkkkkk......'
  ],
  chat: [
    '................', '...kkkkkkkkkk...', '..kwwwwwwwwwwk..', '.kwffffffffffwk.',
    '.kwffffffffffwk.', '.kwffffffffffwk.', '.kwfkffkkffkfwk.', '.kwfkffkkffkfwk.',
    '.kwffffffffffwk.', '.kwffffffffffwk.', '..kttttttttttk..', '...kkktttkkkk...',
    '.....ktkk.......', '.....kk.........', '................', '................'
  ],
  news: [
    '..kkkkkkkkkk....', '..kwwwwwwwwk....', '..kwrrrwrkwkkk..', '..kwpppwrrkwfk..',
    '..kwwwwwwwkwfk..', '..kwnnnhunkwfk..', '..kwnnnhunkwfk..', '..kwwwwwwwkwfk..',
    '..kwddddwwkwfk..', '..kwwwwwwwkwfk..', '..kwdddddwkwfk..', '..kwwwwwwwkwfk..',
    '..kffffffffttk..', '...kkkkkkkkkk...', '................', '................'
  ],
  crown: [
    '................', '.......kk.......', '......kffk......', '......kyyk......',
    '.kk...kook...kk.', 'kffk.koyyok.kffk', 'kyykkoyyyyokkyyk', '.koyyyyffyyyyok.',
    '.koyyykrrkyyyok.', '..kyyykrrkyyyk..', '..koyyykkyyyok..', '..kooooooooook..',
    '..kwwwwwwwwyyk..', '..koyyyoyyyook..', '...kkkkkkkkkk...', '................'
  ],
  note: [
    '................', '................', '..kkkkkkkkkkkk..', '.kywwwwwwwwwwyk.',
    '.koywwwwwwwwyok.', '.kyoywwwwwwyoyk.', '.kyyoywwwwyoyyk.', '.kyyyoywwyoyyyk.',
    '.kyyyyorroryyyk.', '.kyyyyrrrryyyyk.', '.kyyyyyrryyyyyk.', '.kyyyyyyyyyyyyk.',
    '.kooooooooooook.', '..kkkkkkkkkkkk..', '................', '................'
  ]
}
const paths = computed(() => {
  const grouped: Record<string, string> = {}
  const grid = tiles[props.name] || tiles.person
  grid.forEach((line, y) => [...line].forEach((symbol, x) => {
    const color = symbol === 'c' ? props.color || colors.a : colors[symbol]
    if (color) grouped[color] = (grouped[color] || '') + 'M' + x + ' ' + y + 'h1v1h-1z'
  }))
  return grouped
})
</script>

<template>
  <svg viewBox="0 0 16 16" shape-rendering="crispEdges" fill="none" aria-hidden="true">
    <path v-for="(d, color) in paths" :key="color" :d="d" :fill="String(color)" />
  </svg>
</template>
