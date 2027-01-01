import {
  BoxGeometry, Color, DynamicDrawUsage, Group, InstancedMesh,
  Matrix4, MeshLambertMaterial,
} from 'three'

export interface Actor {
  /** 由场景设置世界位置和朝向。局部 +Z 是正面。 */
  root: Group
  update(pose: string, seconds: number): void
  dispose(): void
}

type Paint = string | Color
type Pose = 'IDLE' | 'WALK' | 'WAVE' | 'SIT' | 'WORK' | 'LEISURE' | 'SIT_WAVE' | 'CLIMB' | 'VISIT' | 'SLEEP'

function normalize(action: string): Pose {
  switch (action.toUpperCase()) {
    case 'WALK': case 'WALKING': case 'MOVE': return 'WALK'
    case 'SIT': case 'SITTING': case 'TAKE': return 'SIT'
    case 'SIT_WAVE': return 'SIT_WAVE'
    case 'CLIMB': return 'CLIMB'
    case 'WORK': return 'WORK'
    case 'LEISURE': return 'LEISURE'
    case 'SLEEP': case 'SLEEPING': return 'SLEEP'
    case 'WAVE': return 'WAVE'
    case 'VISIT': return 'VISIT'
    default: return 'IDLE'
  }
}

function joint(parent: Group, x = 0, y = 0, z = 0) {
  const child = new Group()
  child.position.set(x, y, z)
  parent.add(child)
  return child
}

/** 所有体素共享一份单位立方体，每个角色只需一次绘制。骨架留在本地，供动画计算。 */
class VoxelRig {
  readonly base = new Group()
  private blocks: { bone: Group; local: Matrix4; color: Color }[] = []

  box(bone: Group, paint: Paint, x: number, y: number, z: number, w: number, h: number, d: number) {
    const local = new Matrix4().makeScale(w, h, d).setPosition(x, y, z)
    this.blocks.push({ bone, local, color: new Color(paint) })
  }

  build(animate: (pose: Pose, t: number) => void): Actor {
    const root = new Group()
    const geometry = new BoxGeometry()
    const material = new MeshLambertMaterial()
    const model = new InstancedMesh(geometry, material, this.blocks.length)
    model.instanceMatrix.setUsage(DynamicDrawUsage)
    model.scale.setScalar(0.48 / 9)
    model.frustumCulled = false
    this.blocks.forEach(({ color }, i) => model.setColorAt(i, color))
    root.add(model)

    const matrix = new Matrix4()
    let lastFrame = -1
    let lastPose: Pose | undefined
    const update = (action: string, seconds: number) => {
      const pose = normalize(action)
      // 人物帧率与镜头、位移分离，保留像素动画的节奏感。
      const frame = Math.floor(seconds * 24)
      if (frame === lastFrame && pose === lastPose) return
      lastFrame = frame
      lastPose = pose
      animate(pose, frame / 24)
      this.base.updateMatrixWorld(true)
      for (let i = 0; i < this.blocks.length; i++) {
        const { bone, local } = this.blocks[i]
        model.setMatrixAt(i, matrix.multiplyMatrices(bone.matrixWorld, local))
      }
      model.instanceMatrix.needsUpdate = true
    }
    update('IDLE', 0)
    return {
      root, update,
      dispose() {
        root.removeFromParent()
        model.dispose()
        geometry.dispose()
        material.dispose()
      },
    }
  }
}

const hairPalette = ['#392f43', '#623a31', '#2c3149', '#854538', '#d19856', '#41324e']
const skinPalette = ['#ffd9b0', '#f9c49d', '#efac80', '#ffe0bf']
const ivory = '#fff8e2'
const ink = '#27233c'
const denim = '#394568'

export function createStudent(id: number, color: string): Actor {
  const rig = new VoxelRig()
  const add = rig.box.bind(rig)
  const index = Math.abs(Math.trunc(id))
  const style = index % 6
  const hair = new Color(hairPalette[style])
  const shine = hair.clone().lerp(new Color('#ffc5a2'), 0.15)
  const skin = skinPalette[index % skinPalette.length]
  const jacket = new Color(color)
  const rib = jacket.clone().multiplyScalar(0.57)
  const trim = jacket.clone().lerp(new Color(ivory), 0.37)
  const hips = rig.base
  const torso = joint(hips)
  const head = joint(torso, 0, 9.5, 0)
  const eyes = joint(head, 0, 4.1, 5.15)

  // 运动衫、抽绳、袋鼠口袋和后领
  add(hips, denim, 0, 0.45, 0, 8, 3, 5)
  add(torso, jacket, 0, 5, 0, 9.3, 8, 6.4)
  add(torso, rib, 0, 1, 0, 9.5, 1.5, 6.5)
  add(torso, trim, 0, 3, 3.3, 5.4, 2, 0.55)
  add(torso, rib, 0, 7.8, -2.5, 10, 3.5, 4)
  add(torso, ivory, 0, 8.4, 3.3, 5, 1.2, 0.5)
  add(torso, skin, 0, 9.1, 0, 4, 2.4, 4)

  // 头部、刘海、耳朵。眼睑通过局部骨架缩放，闭眼时保留一行深色像素。
  add(head, skin, 0, 5.4, 0, 12, 10.8, 10)
  add(head, hair, 0, 8.9, -0.4, 13.8, 5.6, 11.8)
  add(head, hair, 0, 11.9, -0.5, 10.7, 1.3, 9.5)
  add(head, hair, 0, 4.6, -4.5, 12.7, 7.3, 3.4)
  add(head, shine, -2.8, 10.2, 5.55, 4.4, 1.1, 0.3)
  add(head, hair, -3, 6.25, 5.45, 3.4, 2.5, 0.8)
  add(head, hair, 1, 6.55, 5.45, 1.9, 1.8, 0.8)
  add(head, '#a55452', 0, 1.9, 5.16, 1.9, 0.55, 0.38)

  const limbs = [-1, 1].map(side => {
    add(torso, ivory, 1.4 * side, 6.6, 3.4, 0.55, 2.8, 0.42)
    add(head, hair, side * 5.9, 5.6, -0.4, 1.6, 5.3, 9)
    add(head, skin, side * 6.3, 3.7, 1.4, 1.75, 2.4, 2.8)
    add(head, '#f18e83', side * 4.3, 2.65, 5.1, 1.8, 0.85, 0.34)
    add(eyes, ink, side * 2.9, 0, 0, 1.35, 2.2, 0.55)
    add(eyes, ivory, side * 2.9 - 0.22, 0.54, 0.3, 0.52, 0.54, 0.2)

    const upper = joint(hips, side * 2.1)
    const shin = joint(upper, 0, -4.1)
    add(upper, denim, 0, -1.9, 0, 3.85, 5.2, 4.1)
    add(shin, denim, 0, -1, 0, 3.75, 3.9, 3.8)
    add(shin, ink, 0, -3.25, 0.75, 4, 2.1, 5.9)
    add(shin, ivory, 0, -4.45, 0.75, 4.15, 0.9, 6.1)
    add(shin, color, 0, -2.62, 2.6, 2.9, 0.7, 1.9)

    const arm = joint(torso, side * 5.65, 7.8)
    add(arm, jacket, 0, -1.9, 0, 3.35, 6, 4.5)
    const elbow = joint(arm, 0, -4)
    const sleeve = joint(elbow)
    const wrist = joint(elbow)
    add(sleeve, jacket, 0, -.35, 0, 3.28, 1.1, 4.42)
    add(wrist, rib, 0, -1, 0, 3.4, 1.5, 4.6)
    add(wrist, skin, 0, -2.55, 0, 3, 2.4, 3.3)
    return { side, upper, shin, arm, elbow, sleeve, wrist }
  })

  switch (style) {
    case 0: // 方框眼镜
      for (const x of [-2.9, 2.9]) {
        for (const s of [-1, 1]) {
          add(head, ink, x, 4.1 + s * 1.58, 5.6, 4.7, 0.49, 0.55)
          add(head, ink, x + s * 2.15, 4.1, 5.6, 0.5, 3.3, 0.55)
        }
      }
      add(head, ink, 0, 4.6, 5.6, 1.5, 0.5, 0.5)
      break
    case 1: // 头戴耳机
      for (const side of [-1, 1]) {
        add(head, ink, side * 6.85, 8.2, 0, 1.35, 8.4, 2)
        add(head, rib, side * 7.1, 4.7, 0.5, 2.5, 4.65, 4.5)
        add(head, trim, side * 8.4, 4.7, 0.5, 0.7, 2.7, 2.75)
      }
      add(head, ink, 0, 12.52, 0, 14, 1.5, 2.1)
      break
    case 2: // 鸭舌帽
      add(head, jacket, 0, 11.9, 0, 13.9, 3.8, 11.9)
      add(head, rib, 0, 10.3, 5.9, 14.2, 1.3, 5.5)
      add(head, ivory, 0, 12.1, 6, 2.1, 1.9, 0.6)
      break
    case 3:
      for (const side of [-1, 1]) {
        add(head, hair, 6.3 * side, 10.8, -3.5, 5.1, 5.3, 5.2)
        add(head, trim, side * 6.25, 8.3, -3.2, 4.8, 1.4, 4.9)
      }
      break
    case 4:
      add(head, shine, 1, 12.7, 0, 2.4, 2.8, 2)
      add(head, hair, 2.1, 14.1, 0, 2.4, 1.3, 1.9)
      break
    case 5:
      add(head, hair, 0, 1, -4.95, 12.9, 10.3, 3.4)
      add(head, '#ffdc72', 4.4, 7, 5.55, 3.65, 1.4, 0.7)
      add(head, '#ffdc72', 4.4, 7, 5.55, 1.35, 3.6, 0.84)
  }

  const phase = index * 2.17
  return rig.build((pose, t) => {
    const step = pose === 'WALK' ? Math.sin(t * 10 + phase) : 0
    const climb = pose === 'CLIMB'
    const work = pose === 'WORK'
    const rest = pose === 'LEISURE'
    const sit = pose === 'SIT' || pose === 'SIT_WAVE' || work || rest
    const sleep = pose === 'SLEEP'
    const breathe = Math.sin(t * (rest ? 1.55 : 2.5) + phase)
    const blink = (t + phase) % 3.74 < 0.13
    // 键入有短暂停顿，抬眼看屏幕时手腕放松。
    const typing = work ? Math.min(1, Math.max(0, 2 + 4 * Math.sin(t * 1.32 + phase))) : 0
    const stretch = rest ? Math.max(0, Math.sin(t * .91 + phase)) ** 5 : 0
    hips.position.set(0, sleep ? 6.65 : sit ? 11 : 9 + 0.7 * Math.abs(step),
      sleep ? 6.4 : work ? 1.1 : rest ? 0.95 : 0)
    hips.rotation.x = sleep ? -Math.PI / 2 : 0
    torso.position.y = 0.17 * breathe
    torso.rotation.x = work ? .18 + .025 * typing : rest ? -.22 - .07 * stretch + .018 * breathe : sit ? .1 : 0
    head.rotation.x = work ? -.18 + .09 * typing : rest ? .07 - .12 * stretch : sleep ? 0 : .034 * breathe
    head.rotation.y = sleep ? .07 : (work ? .055 : .16) * Math.sin(t * .97 + phase)
    head.rotation.z = rest ? -.12 + .04 * breathe : pose === 'VISIT' || pose === 'WAVE' ? .13 : 0
    eyes.scale.y = sleep || blink || stretch > .7 ? .18 : 1

    for (const { side, upper, shin, arm, elbow, sleeve, wrist } of limbs) {
      const wave = side > 0 && (pose === 'WAVE' || pose === 'SIT_WAVE')
      upper.rotation.x = sit ? -Math.PI / 2 : step * side * .48
      shin.rotation.x = sit ? Math.PI / 2 : Math.max(0, step * side) * .27
      // 上臂与前臂分开转动。衣袖伸向键盘时保持手掌尺寸不变。
      arm.position.set(side * (work ? 6.1 : 5.65), work ? 8.6 : 7.8, work ? 1.35 : 0)
      arm.rotation.set(0, 0, 0)
      elbow.rotation.set(0, 0, 0)
      sleeve.scale.y = work ? 5 : 1
      wrist.position.y = work ? -3.65 : 0
      if (work) {
        const tap = side * Math.sin(17 * t + phase) * typing
        arm.rotation.x = -2.63 + .055 * tap
        arm.rotation.z = side * .38
        elbow.rotation.x = .87 + .105 * tap
        elbow.rotation.z = -side * .75
      } else if (climb) {
        const reach = Math.sin(12 * t + phase) * side
        arm.rotation.x = -2.36 + .48 * reach
        elbow.rotation.x = -.48
        upper.rotation.x = -.65 + .62 * reach
        shin.rotation.x = .88 - .6 * reach
      } else if (rest) {
        // 单手搭在耳侧，另一手垂下，腿向前伸展并轻轻晃动。
        if (side > 0) {
          arm.rotation.z = 2.29 + .13 * stretch
          arm.rotation.x = -.28
          elbow.rotation.z = 1.1 - .24 * stretch
        } else {
          arm.rotation.z = -.18 - .1 * stretch
          arm.rotation.x = -.4 + .07 * breathe
        }
        shin.rotation.x -= (side > 0 ? .85 : .42) + .14 * stretch + .085 * Math.sin(2.3 * t + phase + side)
      } else {
        arm.rotation.x = wave ? -.22 : sit ? -1.18 : sleep ? -.75 : -step * side * .53
        arm.rotation.z = wave ? 2.37 + .39 * Math.sin(t * 13)
          : side * (sleep ? -.54 : .085 + .03 * breathe)
      }
    }
  })
}

export function createCat(id = 0): Actor {
  const rig = new VoxelRig()
  const add = rig.box.bind(rig)
  const body = rig.base
  const face = joint(body, 0, 2, 4)
  const tail = joint(body, 0, 1, -4.4)
  const eyes = joint(face, 0, 1.8, 3.6)
  const fur = '#f6ad53'
  const stripe = '#b55f30'
  add(body, fur, 0, 0, 0, 6.9, 6, 10)
  add(body, ivory, 0, -1, 3.2, 6.4, 4.2, 4.7)
  for (const z of [-2.8, -0.3]) add(body, stripe, 0, 2.9, z, 7, 0.55, 1.23)
  add(face, fur, 0, 2, 0, 8.8, 7.5, 7)
  add(face, ivory, 0, 0.05, 2.5, 7.65, 3.8, 2.3)
  add(face, stripe, 0, 4.75, 2.75, 1.12, 2.2, 1.7)
  add(face, '#dd7061', 0, 0.58, 3.75, 1.25, 0.87, 0.46)
  add(tail, fur, 0, 3, -0.5, 1.7, 7, 1.8)
  add(tail, stripe, 0, 5.8, -0.5, 1.81, 1.4, 1.91)
  add(tail, ivory, 0, 7.4, -0.5, 1.74, 1.9, 1.94)
  const paws: { leg: Group; phase: number }[] = []
  for (const side of [-1, 1]) {
    add(face, fur, side * 3, 6.56, 0, 2.55, 3.1, 2.42)
    add(face, '#f88783', side * 3, 6.43, 1, 1.49, 1.93, 0.64)
    add(eyes, ink, side * 2.44, 0, 0, 0.97, 1.9, 0.45)
    add(face, ivory, side * 4.1, 0.19, 3.28, 3.7, 0.39, 0.63)
    for (const dir of [-1, 1]) {
      const leg = joint(body, 2 * side, -1.9, dir * 3.5)
      add(leg, fur, 0, -1.46, 0, 2.38, 3.2, 2.1)
      add(leg, ivory, 0, -3.47, 0.34, 2.49, 1.43, 2.8)
      paws.push({ leg, phase: dir * side })
    }
  }
  return rig.build((pose, t) => {
    const sleep = pose === 'SLEEP'
    const step = pose === 'WALK' ? Math.sin(t * 12 + id) : 0
    body.position.y = sleep ? 3 : 6.1 + Math.abs(step) * 0.48
    face.rotation.y = sleep ? 0.41 : Math.sin(t * 1.33 + id) * 0.34
    face.rotation.x = sleep ? 0.48 : -0.08 + Math.sin(t * 2) * 0.1
    eyes.scale.y = sleep || (t + id) % 4 < 0.22 ? 0.17 : 1
    tail.rotation.z = sleep ? 1.49 : Math.sin(t * 2.14 + id) * 0.43
    tail.rotation.x = sleep ? 0.18 : -0.42
    for (const { leg, phase } of paws) {
      leg.rotation.x = sleep ? -1.28 : step * phase * 0.64
      leg.scale.y = sleep ? 0.44 : 1
    }
  })
}
