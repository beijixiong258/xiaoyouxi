import * as THREE from 'three'

export const palettes = [
  { wall: 0xffdfac, trim: 0xd07b4f, quilt: 0xf77858, pale: 0xffb475, ink: '#904529' },
  { wall: 0xcaf4d8, trim: 0x3c9687, quilt: 0x36b49e, pale: 0x86e4c4, ink: '#246458' },
  { wall: 0xe5d7fa, trim: 0x8365ac, quilt: 0x9985db, pale: 0xe0b2ed, ink: '#5f468d' },
]
type Palette = typeof palettes[number]
const wood = 0xb07048
const honey = 0xe6a061
const oak = 0xf9ca81
const dark = 0x874f3f
const cream = 0xfff2cf
const navy = 0x433747

// Build static details in batches. A room full of books and tiles costs a few draw calls.
class Blocks {
  private cubes: [THREE.Matrix4, number][] = []
  constructor(public offset = 0) {}
  box(x: number, y: number, z: number, w: number, h: number, d: number, color: number) {
    const matrix = new THREE.Matrix4().makeScale(w, h, d).setPosition(this.offset + x, y, z)
    this.cubes.push([matrix, color])
  }
  bake(group: THREE.Group, geometry: THREE.BoxGeometry, luminous = false) {
    const material = luminous ? new THREE.MeshBasicMaterial() : new THREE.MeshLambertMaterial()
    const mesh = new THREE.InstancedMesh(geometry, material, this.cubes.length)
    const tint = new THREE.Color()
    this.cubes.forEach(([matrix, color], i) => {
      mesh.setMatrixAt(i, matrix)
      mesh.setColorAt(i, tint.setHex(color))
    })
    group.add(mesh)
    this.cubes = []
    return mesh
  }
}

function plant(b: Blocks, x: number, y: number, z: number, s: number, pot: number) {
  const cube = (a: number, h: number, c: number, w: number, v: number, d: number, color: number) =>
    b.box(x + a * s, y + h * s, z + c * s, w * s, v * s, d * s, color)
  cube(0, .23, 0, .56, .49, .56, pot)
  cube(0, .46, 0, .67, .14, .67, cream)
  cube(0, .55, 0, .55, .05, .55, dark)
  cube(0, .87, 0, .09, .8, .1, 0x457748)
  cube(.16, .84, .08, .48, .16, .34, 0x358356)
  cube(-.15, 1, .09, .52, .24, .33, 0x60b259)
  cube(-.34, 1.15, .06, .17, .19, .31, 0xa4da5c)
  cube(.16, 1.23, -.02, .32, .19, .26, 0x85c54b)
  cube(.3, 1.37, -.08, .16, .21, .23, 0xa4da5c)
  cube(-.05, 1.37, -.24, .26, .38, .2, 0x70b049)
}

const icons = [
  ['0110110', '1111111', '1211111', '1111111', '0111110', '0011100', '0001000'],
  ['0001000', '0101010', '0111110', '0011100', '1111111', '0211120', '0011100'],
  ['0001000', '0011100', '1111111', '0121110', '0011100', '0110110', '0100010'],
]

function backdrop(b: Blocks, sky: Blocks, glow: Blocks, p: Palette, i: number) {
  b.box(6, 2, -.014, 11.98, 4, .24, p.wall)
  b.box(6, 4, 0, 12.02, .18, .37, p.trim)
  b.box(6, 3.84, .12, 11.98, .12, .14, cream)
  b.box(6, .26, .102, 11.98, .52, .12, honey)
  b.box(6, .57, .11, 11.98, .085, .19, oak)
  for (const x of [.15, 11.85]) b.box(x, 1.98, .08, .22, 3.9, .31, p.trim)

  // Deep window reveals, stepped curtains, clouds, and a skyline outside each room.
  b.box(6, 2.25, .132, 3.25, 2.58, .12, p.trim)
  b.box(6, 2.3, .2, 3.08, 2.38, .09, cream)
  sky.box(6, 2.3, .26, 2.87, 2.16, .06, 0x8bdaff)
  sky.box(6, 1.66, .297, 2.86, .86, .025, 0xb2ebfb)
  sky.box(5.4, 2.8, .31, 1.05, .16, .04, 0xfffbef)
  sky.box(5.28, 2.95, .31, .52, .16, .04, 0xfffbef)
  sky.box(6.87, 2.3, .31, .73, .16, .04, 0xfffbef)
  for (let n = 0; n < 9; n++) {
    const h = [.34, .64, .48, .32][(n + i) % 4]
    sky.box(4.73 + n * .316, 1.22 + h / 2, .325, .32, h, .04, n % 2 ? 0x69b9d3 : 0x82cedd)
  }
  b.box(6, 2.27, .375, .12, 2.29, .085, cream)
  b.box(6, 2.63, .375, 2.89, .105, .085, cream)
  b.box(6, 1.12, .3, 3.48, .14, .55, oak)
  b.box(6, 3.57, .31, 3.9, .07, .095, dark)
  for (const s of [-1, 1]) {
    b.box(6 + s * 1.56, 2.39, .37, .47, 2.29, .19, p.quilt)
    b.box(6 + s * 1.75, 2.44, .395, .19, 2.3, .21, p.pale)
    b.box(6 + s * 1.33, 3.04, .37, .16, 1.03, .19, p.quilt)
    b.box(6 + s * 1.2, 3.27, .37, .16, .57, .19, p.pale)
    b.box(6 + s * 1.62, 2.05, .39, .62, .13, .26, 0xffcf55)
  }
  plant(b, 5.15, 1.21, .45, .4, 0xffaf60)
  b.box(6.78, 1.46, .46, .23, .51, .21, p.trim)
  glow.box(6.78, 1.76, .46, .34, .17, .32, 0xffdd6f)

  // Hand-pixelled posters and shelves.
  for (const x of [1.11, 10.89]) {
    b.box(x, 2.46, .16, 1.2, 1.39, .12, dark)
    b.box(x, 2.46, .24, 1.05, 1.24, .06, cream)
    icons[(i + (x > 6 ? 1 : 0)) % 3].forEach((row, j) => {
      for (let k = 0; k < row.length; k++) {
        if (row[k] !== '0') b.box(x + (k - 3) * .12, 2.48 - (j - 3) * .12, .29, .122, .122, .06,
          row[k] === '2' ? 0xffcf5c : p.quilt)
      }
    })
  }
  for (const x of [2.94, 9.06]) {
    b.box(x, 2.47, .34, 1.9, .13, .5, wood)
    b.box(x, 2.54, .34, 1.94, .07, .52, oak)
    for (let n = 0; n < 5; n++) {
      const h = [.51, .63, .55, .45, .6][n]
      const bx = x - .72 + n * .18
      b.box(bx, 2.58 + h / 2, .33, .165, h, .34, [p.trim, 0xf37356, cream, p.quilt, 0xf6b741][n])
      b.box(bx, 2.68, .51, .13, .042, .03, cream)
    }
    plant(b, x + .53, 2.57, .35, .5, p.pale)
  }
}

// 上铺沿 X 轴摆放。局部坐标 u 朝向床尾（中央过道），v 朝向椅子。
// 左右镜像整套家具，床头、书柜和梯子的相对位置始终一致。
function loft(b: Blocks, glow: Blocks, p: Palette, slot: number) {
  const left = slot % 2 === 0
  const x = left ? 2.25 : 9.75
  const z = slot < 2 ? 1.67 : 5.86
  const sign = left ? 1 : -1
  function box(u: number, y: number, v: number, w: number, h: number, d: number, color: number, lit = false) {
    const target = lit ? glow : b
    target.box(x + sign * u, y, z + v, w, h, d, color)
  }

  const steel = 0x656273
  const enamel = 0xffefd4
  const quilt = slot === 0 || slot === 3 ? p.quilt : p.pale
  const edge = quilt === p.quilt ? p.pale : p.quilt

  // 抬高床架，床板下方净高 2.04。立柱落地，床尾的梯子直接连到护栏缺口。
  box(.04, .005, .12, 3.64, .01, 1.99, 0xe6aa72)
  box(0, .014, .06, 3.49, .011, 1.74, 0xd79861)
  for (const u of [-1.69, 1.69]) {
    for (const v of [-.76, .76]) {
      box(u, 1.35, v, .115, 2.7, .115, steel)
      box(u, .09, v, .16, .18, .16, navy)
      box(u, 2.74, v, .15, .11, .15, enamel)
    }
    box(u, 2.7, 0, .12, .095, 1.59, steel)
    box(u, 2.42, 0, .085, .46, 1.41, u < 0 ? p.trim : honey)
  }
  box(0, 2.118, 0, 3.43, .156, 1.59, wood)
  box(0, 2.197, .02, 3.52, .115, 1.63, oak)
  box(0, 2.097, .812, 3.51, .09, .068, p.trim)
  box(0, 2.007, .41, 1.13, .046, .14, 0xffedb2, true)

  // 棉垫、双色包边的被单、朝向外侧墙面的枕头。卧姿接触面 y=2.50。
  box(0, 2.302, 0, 3.29, .14, 1.45, cream)
  box(-1.05, 2.427, 0, .72, .145, 1.06, 0xfff9ea)
  box(-1.31, 2.497, 0, .048, .012, 1.02, p.pale)
  box(.485, 2.415, 0, 2.295, .14, 1.5, quilt)
  box(-.565, 2.45, 0, .22, .1, 1.515, 0xfff4d7)
  box(1.4, 2.482, 0, .11, .035, 1.5, edge)
  box(1.23, 2.482, 0, .075, .035, 1.5, cream)
  for (const v of [-.63, .63]) {
    box(.37, 2.49, v, 1.58, .02, .046, edge)
  }
  for (const u of [-.125, .61]) {
    box(u, 2.489, 0, .28, .02, .095, cream)
    box(u, 2.49, 0, .095, .02, .28, cream)
  }

  // 前护栏和床尾梯。后沿保持低矮，方便从过道看到后排室友。
  box(-.35, 2.8, .782, 2.76, .097, .105, enamel)
  for (const u of [-1.69, -.77, .11, .99]) {
    box(u, 2.515, .782, .069, .53, .079, enamel)
  }
  for (const u of [.99, 1.69]) {
    box(u, 1.155, .875, .092, 2.31, .104, steel)
    box(u, 2.49, .875, .097, .57, .11, enamel)
  }
  for (let rung = 1; rung <= 6; rung++) {
    box(1.34, rung * .35, .887, .69, .082, .126, enamel)
  }

  // 下桌一侧为连体书柜，外加抽屉，另一侧给梯子留出脚位。
  box(-1.299, 1.02, -.24, .64, 2.02, .99, wood)
  for (const u of [-1.58, -1.02]) box(u, 1.015, .51, .083, 2.03, .75, honey)
  for (const y of [.1, .96, 1.55, 1.99]) box(-1.3, y, .5, .61, .08, .78, oak)
  for (const y of [.27, .54, .81]) {
    box(-1.3, y, .565, .49, .245, .63, honey)
    box(-1.3, y + .045, .895, .22, .043, .045, cream)
  }
  for (let k = 0; k < 4; k++) {
    const height = [.36, .44, .32, .39][(k + slot) % 4]
    const color = [p.trim, 0xf78552, 0xf9e4b6, 0x50998f][k]
    box(-1.48 + k * .12, 1 + height / 2, .64, .106, height, .4, color)
    box(-1.48 + k * .12, 1.084, .849, .098, .03, .025, cream)
  }
  box(-1.31, 1.726, .62, .43, .27, .47, p.pale)
  box(-1.31, 1.76, .86, .22, .07, .025, cream)
  box(0, 1.01, -.074, 1.96, 1.97, .075, 0xe7ae72)
  box(0, .19, .13, 1.94, .19, .16, wood)
  box(.929, .449, .48, .098, .89, .95, wood)
  box(0, .905, .514, 2.02, .139, 1.09, honey)
  box(0, .984, .52, 2.047, .06, 1.09, oak)

  // 显示器和背光键盘靠近桌沿，屏幕在等距视角下可见。
  box(0, 1.051, .36, .51, .072, .34, steel)
  box(0, 1.197, .36, .122, .247, .137, navy)
  box(0, 1.48, .46, 1.11, .676, .146, navy)
  box(0, 1.482, .537, .96, .534, .024, 0x234967)
  for (let j = 0; j < 4; j++) {
    const len = [3, 5, 2, 4][(j + slot) % 4] * .12
    box(sign * (-.385 + len / 2), 1.65 - .109 * j, .556, len, .053, .02, j % 3 ? 0x99fce4 : 0xffcd66, true)
  }
  box(0, 1.048, .875, .89, .064, .292, navy)
  for (const v of [.805, .92]) box(0, 1.089, v, .765, .034, .067, 0xafcbcc)
  box(.574, 1.064, .877, .149, .089, .207, 0xfff7eb)
  box(-.738, 1.159, .77, .208, .29, .216, quilt)
  box(-.738, 1.305, .77, .167, .016, .172, dark)
  box(-.854, 1.178, .77, .093, .134, .066, quilt)
  box(.777, 1.086, .362, .286, .127, .28, p.trim)
  box(.801, 1.379, .311, .057, .57, .079, p.trim)
  box(.776, 1.706, .38, .285, .187, .279, 0xffbb53)
  box(.776, 1.588, .38, .347, .065, .318, 0xffefb2, true)

  // 椅子中心比上铺前移 1.45，坐垫高度与角色的坐姿一致。
  box(0, .015, 1.47, .94, .023, .88, 0xd99c68)
  box(0, .062, 1.45, .759, .092, .147, steel)
  box(0, .062, 1.45, .147, .092, .733, steel)
  box(0, .231, 1.45, .154, .353, .154, steel)
  box(0, .396, 1.45, .798, .168, .727, p.trim)
  box(0, .765, 1.788, .8, .705, .126, quilt)
  box(0, .933, 1.862, .581, .086, .039, cream)
}

function exterior(b: Blocks, x: number, z: number, seed: number) {
  b.box(x + .09, .013, z + .064, 1.44, .019, .86, 0xd8b88d)
  b.box(x, .2, z, 1.2, .39, .7, wood)
  b.box(x, .38, z, 1.33, .13, .79, honey)
  for (let n = -2; n <= 2; n++) {
    const h = .62 + .12 * ((n + seed + 2) % 3)
    const u = x + n * .23
    b.box(u, h - .14, z, .32, .36, .57, n % 2 ? 0x509651 : 0x73b857)
    b.box(u, h + .05, z, .26, .16, .46, n % 2 ? 0x8dd165 : 0xa4d559)
    if (n % 2 === 0) {
      b.box(u, h + .17, z + .07, .19, .12, .19, seed % 2 ? 0xff7962 : 0xfff4e6)
      b.box(u, h + .23, z + .085, .076, .057, .086, 0xffc238)
    }
  }
}

function floor(b: Blocks, glow: Blocks, p: Palette, i: number) {
  // Layered foundation, floating-garden trim and trails of ivy.
  b.box(6, -1.05, 6, 12, .6, 11.5, 0x865449)
  b.box(6, -.67, 6, 12, .33, 12.05, 0xb96e46)
  b.box(6, -.42, 6, 12, .2, 12.37, 0xf9ba72)
  b.box(6, -.24, 6, 12, .23, 12.4, 0x6caa50)
  b.box(6, -.133, 6, 12, .105, 12.49, 0x9edb68)
  for (let k = 0; k < 12; k++) {
    const x = k + .5
    b.box(x, -.71, 12.023, .96, .35, .07, k % 3 ? 0xc1824f : 0x995439)
    if ((k + i) % 4 === 1) {
      for (let j = 0; j < 5; j++) {
        const height = [.33, .61, 1.15, .7, .31][j]
        b.box(x + (j - 2) * .19, -.18 - height / 2, 12.26, .218, height, .15,
          j % 2 ? 0x6aae54 : 0x459b4f)
      }
      b.box(x, -.53, 12.4, .15, .13, .16, 0xaada5b)
    }
  }
  // Offset planks with alternating shades.
  b.box(6, -.09, 4.49, 12, .13, 9.025, 0xcf915f)
  const grain = [0xf9cd92, 0xf8c58c, 0xf7be83, 0xf5c784, 0xffd299]
  for (let r = 0; r < 15; r++) {
    for (let c = 0; c <= 4; c++) {
      const x = c * 3 - (r % 2) * 1.5
      if (x >= 12) continue
      const width = Math.min(12, x + 3) - Math.max(0, x)
      b.box(Math.max(0, x) + width / 2, -.027, .3 + .6 * r, width - .025, .054, .573, grain[(r * 2 + c * 3 + i) % grain.length])
    }
  }
  // Woven rug. Leave the central aisle and door clear.
  b.box(6, .018, 4.63, 3.73, .042, 4.86, p.trim)
  b.box(6, .044, 4.63, 3.55, .025, 4.68, p.pale)
  b.box(6, .059, 4.63, 3.28, .012, 4.36, p.quilt)
  for (const z of [2.63, 6.63]) {
    b.box(6, .067, z, 3.13, .013, .056, cream)
    for (let k = 0; k < 17; k++) b.box(4.37 + .2 * k, .027, z + (z < 4 ? -.49 : .49), .09, .03, .22, cream)
  }
  for (let j = -3; j <= 3; j++) {
    for (const sign of [-1, 1]) {
      b.box(6 + sign * (3 - Math.abs(j)) * .2, .074, 4.63 + j * .2, .21, .022, .21, p.pale)
    }
  }
  b.box(6, .075, 4.63, .22, .026, .22, cream)

  // Low cutaway walls. The front is deliberately open to see visitors.
  for (const x of [0, 12]) {
    if (i !== 0 && x === 0) continue
    b.box(x, .38, 4.52, .23, .8, 9.1, p.trim)
    b.box(x, .83, 4.52, .33, .12, 9.14, cream)
    b.box(x, 1.71, .68, .24, 2.1, 1.24, p.wall)
    b.box(x, 2.8, .68, .33, .13, 1.28, p.trim)
    b.box(x, 1.2, 1.82, .24, 1.14, 1.12, p.wall)
    b.box(x, 1.82, 1.82, .33, .13, 1.12, p.trim)
  }
  for (const x of [2.3, 9.7]) {
    b.box(x, .23, 8.95, 4.6, .47, .18, p.wall)
    b.box(x, .49, 8.95, 4.62, .1, .27, p.trim)
    b.box(x, .19, 9.06, 4.6, .09, .055, p.pale)
    exterior(b, x, 9.47, i + Math.floor(x))
  }
  for (const x of [4.56, 7.44]) {
    b.box(x, .53, 8.98, .3, 1.08, .35, wood)
    b.box(x, 1.09, 8.98, .43, .15, .45, honey)
    glow.box(x, 1.34, 8.98, .32, .36, .32, 0xffe48b)
    b.box(x, 1.56, 8.98, .46, .12, .46, p.trim)
    b.box(x, 1.67, 8.98, .23, .12, .22, p.trim)
  }
  plant(b, .64, .03, .6, .9, p.quilt)
  plant(b, 11.32, .03, .62, .93, p.quilt)
  b.box(6, -.085, 10.55, 12, .13, 3, 0xbc987b)
  for (let x = 0; x < 12; x++) {
    for (let n = 0; n < 3; n++) {
      b.box(x + .5, -.028, 9.5 + n, .974, .058, .974, (x + n) % 2 ? 0xffebbe : 0xefd3a4)
    }
  }
  b.box(6, .011, 11.97, 12, .1, .16, cream)
  // A water bowl and a single taped delivery on the corridor side.
  if (i === 1) {
    b.box(1.28, .015, 9.58, .81, .025, .58, 0xd8b88d)
    b.box(1.22, .12, 9.53, .67, .22, .48, 0xf47f5e)
    b.box(1.22, .23, 9.53, .55, .038, .37, 0x8fcce3)
    b.box(1.08, .26, 9.53, .14, .022, .07, cream)
  } else {
    const x = i ? 10.96 : 1.03
    b.box(x + .07, .014, 9.52, .92, .022, .84, 0xd5b486)
    b.box(x, .27, 9.47, .78, .54, .77, 0xd68e4e)
    b.box(x, .548, 9.47, .8, .06, .78, 0xf1b974)
    b.box(x, .549, 9.47, .14, .08, .81, 0xffde93)
    b.box(x, .375, 9.86, .14, .28, .023, 0xffde93)
    b.box(x - .18, .59, 9.64, .17, .02, .22, cream)
  }
  b.box(6, .028, 9.79, 2.61, .05, 1.18, p.trim)
  b.box(6, .058, 9.79, 2.32, .035, .97, p.pale)
}

export function makeDiorama(scene: THREE.Scene) {
  const rooms = new THREE.Group()
  const backWall = new THREE.Group()
  const geometry = new THREE.BoxGeometry(1, 1, 1)
  const furniture = new Blocks(), wall = new Blocks(), glass = new Blocks()
  const outside = new Blocks(), inside = new Blocks()
  palettes.forEach((p, i) => {
    for (const part of [furniture, wall, glass, outside, inside]) part.offset = i * 12
    floor(furniture, inside, p, i)
    backdrop(wall, glass, outside, p, i)
    for (let slot = 0; slot < 4; slot++) {
      loft(furniture, inside, p, slot)
    }
  })
  const draws = [
    furniture.bake(rooms, geometry), wall.bake(backWall, geometry),
    glass.bake(backWall, geometry, true), outside.bake(backWall, geometry, true),
    inside.bake(rooms, geometry, true),
  ]
  const sun = new THREE.DirectionalLight(0xfff0d6, 1.72)
  sun.position.set(-6, 10, 6)
  const ambient = new THREE.HemisphereLight(0xfff9f2, 0xffc8bd, 1.92)
  const edges = new THREE.DirectionalLight(0xd5ebff, .64)
  edges.position.set(1, 3, -5)
  const lamps = palettes.map((_, i) => {
    const lamp = new THREE.PointLight(0xffb95f, 0, 9, 1.28)
    lamp.position.set(i * 12 + 6, 3.6, 4.6)
    return lamp
  })
  scene.add(rooms, backWall, ambient, sun, edges, ...lamps)
  return {
    angle(yaw: number) { backWall.visible = Math.cos(yaw) > -.02 },
    lighting(night: boolean) {
      ambient.color.set(night ? 0xa8b8ff : 0xfff9f2)
      ambient.groundColor.set(night ? 0x755aa8 : 0xffc8bd)
      ambient.intensity = night ? .9 : 1.92
      sun.color.set(night ? 0xb2c7ff : 0xfff0d6)
      sun.intensity = night ? .57 : 1.72
      draws[2].material.color.set(night ? 0x4568c6 : 0xffffff)
      for (const lamp of lamps) lamp.intensity = night ? 21 : 0
    },
    dispose() {
      scene.remove(rooms, backWall, sun, ambient, edges, ...lamps)
      for (const part of draws) {
        part.material.dispose()
        part.dispose()
      }
      geometry.dispose()
    },
  }
}

