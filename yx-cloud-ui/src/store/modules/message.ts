import { defineStore } from 'pinia'
import { getUnreadCount, listMessage, markRead as markReadApi, markAllRead as markAllReadApi } from '@/api/system/message'
import { getToken } from '@/utils/auth'
import { MessageWebSocket } from '@/utils/websocket'

/** 消息视图对象 */
export interface MessageVO {
  id: string
  msgType: string
  msgTypeLabel: string
  title: string
  content: string
  senderId: string
  senderName: string
  processInstanceId: string | null
  processName: string | null
  taskId: string | null
  isRead: number
  createTime: string
}

interface MessageState {
  unreadCount: number
  recentMessages: MessageVO[]
  wsConnected: boolean
}

/** WebSocket 实例（模块级别，不放入响应式状态） */
let ws: MessageWebSocket | null = null

const useMessageStore = defineStore(
  'message',
  {
    state: (): MessageState => ({
      unreadCount: 0,
      recentMessages: [],
      wsConnected: false
    }),
    actions: {
      /** 初始化：获取未读数 + 建立 WebSocket 连接 */
      async init() {
        // 获取未读消息数
        try {
          const res = await getUnreadCount()
          this.unreadCount = res.data ?? 0
        } catch (e) {
          console.error('[MessageStore] 获取未读数失败', e)
        }

        // 建立 WebSocket 连接
        const token = getToken()
        if (!token) {
          console.warn('[MessageStore] 未获取到 Token，跳过 WebSocket 连接')
          return
        }

        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
        const host = window.location.host
        const wsUrl = `${protocol}//${host}/ws/message?token=${encodeURIComponent(token)}`

        ws = new MessageWebSocket(wsUrl, (data: any) => {
          this.handleNewMessage(data)
        })
        ws.connect()
        this.wsConnected = true
      },

      /** 拉取最近消息列表（最多10条，用于铃铛下拉面板），同步刷新未读数 */
      async fetchRecentMessages() {
        try {
          const [listRes, countRes] = await Promise.all([
            listMessage({ pageNum: 1, pageSize: 10 }),
            getUnreadCount()
          ])
          this.recentMessages = listRes.rows || []
          this.unreadCount = countRes.data ?? 0
        } catch (e) {
          console.error('[MessageStore] 拉取最近消息失败', e)
        }
      },

      /** 处理 WebSocket 推送的新消息 */
      handleNewMessage(message: MessageVO) {
        this.unreadCount++
        this.recentMessages.unshift(message)
        // 保持最近消息列表最多 10 条
        if (this.recentMessages.length > 10) {
          this.recentMessages = this.recentMessages.slice(0, 10)
        }
      },

      /** 标记单条消息已读 */
      async markRead(id: string) {
        try {
          await markReadApi(id)
          if (this.unreadCount > 0) {
            this.unreadCount--
          }
          // 更新 recentMessages 中对应消息的已读状态
          const msg = this.recentMessages.find(m => m.id === id)
          if (msg) {
            msg.isRead = 1
          }
        } catch (e) {
          console.error('[MessageStore] 标记已读失败', e)
          throw e
        }
      },

      /** 全部标记已读 */
      async markAllRead() {
        try {
          await markAllReadApi()
          this.unreadCount = 0
          this.recentMessages.forEach(m => {
            m.isRead = 1
          })
        } catch (e) {
          console.error('[MessageStore] 全部标记已读失败', e)
          throw e
        }
      },

      /** 关闭 WebSocket 并重置所有状态 */
      reset() {
        if (ws) {
          ws.close()
          ws = null
        }
        this.unreadCount = 0
        this.recentMessages = []
        this.wsConnected = false
      }
    }
  })

export default useMessageStore
