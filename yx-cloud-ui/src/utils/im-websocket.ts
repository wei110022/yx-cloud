import { Client, type IMessage, type StompSubscription } from '@stomp/stompjs'
import { getToken } from '@/utils/auth'
import useUserStore from '@/store/modules/user'

let stompClient: Client | null = null
const subscriptions: Map<string, StompSubscription> = new Map()

/**
 * 获取 WebSocket 连接地址
 */
function getWsUrl(): string {
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  // 开发环境通过 vite proxy（/ws -> 网关），生产环境直连
  return `${protocol}//${window.location.host}/ws/im`
}

/**
 * 连接 IM WebSocket（STOMP）
 */
export function connectIm(): Promise<void> {
  return new Promise((resolve, reject) => {
    if (stompClient && stompClient.connected) {
      resolve()
      return
    }

    const userStore = useUserStore()
    const token = getToken() || ''
    const userId = String(userStore.id || '')
    const username = userStore.name || ''

    stompClient = new Client({
      brokerURL: getWsUrl(),
      connectHeaders: {
        token,
        userId,
        username,
        tenantId: '0'
      },
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        console.log('[IM] WebSocket 连接成功')
        resolve()
      },
      onStompError: (frame) => {
        console.error('[IM] STOMP 错误:', frame.headers['message'])
        reject(new Error(frame.headers['message']))
      },
      onDisconnect: () => {
        console.log('[IM] WebSocket 断开')
      }
    })

    stompClient.activate()
  })
}

/**
 * 订阅会话消息
 */
export function subscribeSession(sessionId: number, callback: (message: any) => void): void {
  if (!stompClient || !stompClient.connected) {
    console.warn('[IM] 未连接，无法订阅')
    return
  }

  const destination = `/topic/session/${sessionId}`
  if (subscriptions.has(destination)) {
    return
  }

  const sub = stompClient.subscribe(destination, (msg: IMessage) => {
    try {
      const data = JSON.parse(msg.body)
      callback(data)
    } catch (e) {
      console.error('[IM] 消息解析失败:', e)
    }
  })
  subscriptions.set(destination, sub)
}

/**
 * 取消订阅会话
 */
export function unsubscribeSession(sessionId: number): void {
  const destination = `/topic/session/${sessionId}`
  const sub = subscriptions.get(destination)
  if (sub) {
    sub.unsubscribe()
    subscriptions.delete(destination)
  }
}

/**
 * 断开 IM WebSocket 连接
 */
export function disconnectIm(): void {
  if (stompClient) {
    subscriptions.forEach((sub) => sub.unsubscribe())
    subscriptions.clear()
    stompClient.deactivate()
    stompClient = null
  }
}

/**
 * 判断是否已连接
 */
export function isImConnected(): boolean {
  return stompClient !== null && stompClient.connected
}
