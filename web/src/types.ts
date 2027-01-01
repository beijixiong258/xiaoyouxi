export interface DeskActivity {
  kind: 'WORK' | 'LEISURE'
  text: string
  endsAt: number
}

export interface Player {
  activity: DeskActivity | null
  id: number
  nickname: string
  color: string
  roomId: number
  slot: number
  online: boolean
  pose: string
  x: number
  z: number
  targetId: number | null
}

export interface Room {
  id: number
  name: string
  index: number
  capacity: number
}

export interface Message {
  id: number
  authorId: number
  author: string
  text: string
  channel: string
  targetId: number | null
  at: number
}

export interface World {
  serverTime: number
  name: string
  me: number
  admin: boolean
  rooms: Room[]
  players: Player[]
  messages: Message[]
  night: boolean
  rain: boolean
  cats: boolean
  notice: string
  digest: string
}

export interface Action {
  kind?: DeskActivity['kind']
  minutes?: number
  type: string
  x?: number
  z?: number
  targetId?: number
  text?: string
  channel?: string
  color?: string
}

export interface Account {
  id: number
  username: string
  nickname: string
  roomId: number
  slot: number
  enabled: boolean
  admin: boolean
}

export interface MemberForm {
  username: string
  nickname: string
  password?: string
  roomId: number
  slot: number
  enabled: boolean
}

export interface BuildingForm {
  name: string
  rooms: string[]
}

export interface UserSession {
  authenticated: boolean
  csrf: string
  name: string
  mustChange: boolean
}
