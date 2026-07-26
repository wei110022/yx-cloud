/**
 * WebSocket 工具类 - 消息通知中心
 * 支持自动重连和心跳保活
 */
export class MessageWebSocket {
  private url: string
  private onMessage: (data: any) => void
  private ws: WebSocket | null = null
  private reconnectCount: number = 0
  private maxReconnect: number = 3
  private reconnectDelay: number = 5000
  private heartbeatTimer: ReturnType<typeof setInterval> | null = null
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null

  constructor(url: string, onMessage: (data: any) => void) {
    this.url = url
    this.onMessage = onMessage
  }

  /** 建立 WebSocket 连接 */
  connect(): void {
    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      return
    }

    this.ws = new WebSocket(this.url)

    this.ws.onopen = () => {
      console.log('[WebSocket] 连接已建立')
      this.reconnectCount = 0
      this.startHeartbeat()
    }

    this.ws.onmessage = (event: MessageEvent) => {
      try {
        const data = JSON.parse(event.data)
        this.onMessage(data)
      } catch (e) {
        // 非 JSON 消息（如 pong 响应），忽略
      }
    }

    this.ws.onclose = (event: CloseEvent) => {
      console.log('[WebSocket] 连接已关闭', event.code, event.reason)
      this.stopHeartbeat()
      // 非正常关闭且非认证失败时尝试重连
      if (event.code !== 1000 && event.code !== 4001) {
        this.reconnect()
      }
    }

    this.ws.onerror = (event: Event) => {
      console.error('[WebSocket] 连接错误', event)
    }
  }

  /** 关闭 WebSocket 连接 */
  close(): void {
    this.stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    // 重置重连计数，防止关闭后仍触发重连
    this.reconnectCount = this.maxReconnect
    if (this.ws) {
      this.ws.close(1000, '主动关闭')
      this.ws = null
    }
  }

  /** 重连逻辑：5 秒延迟，最多 3 次 */
  private reconnect(): void {
    if (this.reconnectCount >= this.maxReconnect) {
      console.warn('[WebSocket] 已达最大重连次数，停止重连')
      return
    }
    this.reconnectCount++
    console.log(`[WebSocket] ${this.reconnectDelay / 1000}秒后尝试第${this.reconnectCount}次重连...`)
    this.reconnectTimer = setTimeout(() => {
      this.connect()
    }, this.reconnectDelay)
  }

  /** 启动心跳：每 30 秒发送 ping */
  private startHeartbeat(): void {
    this.stopHeartbeat()
    this.heartbeatTimer = setInterval(() => {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.ws.send('ping')
      }
    }, 30000)
  }

  /** 停止心跳 */
  private stopHeartbeat(): void {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }
}
