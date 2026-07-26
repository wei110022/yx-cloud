<template>
  <div class="im-app" @click="closePopups">
    <!-- 左侧导航栏 -->
    <nav class="im-nav">
      <div class="nav-top">
        <div class="nav-user" @click.stop="showProfile($event, myProfile)">
          <el-avatar :size="34" class="user-avatar">{{ myProfile.name.slice(0,1) }}</el-avatar>
          <span class="online-dot"></span>
        </div>
        <div class="nav-icon" :class="{ active: navActive === 'chat' }" title="消息" @click="navActive = 'chat'">
          <el-icon :size="20"><ChatDotRound /></el-icon>
          <span class="nav-label">消息</span>
        </div>
        <div class="nav-icon" :class="{ active: navActive === 'contact' }" title="通讯录" @click="navActive = 'contact'; loadContacts()">
          <el-icon :size="20"><User /></el-icon>
          <span class="nav-label">通讯录</span>
        </div>
        <div class="nav-icon" :class="{ active: navActive === 'moment' }" title="讨论圈" @click="navActive = 'moment'; loadMoments()">
          <el-icon :size="20"><Star /></el-icon>
          <span class="nav-label">讨论圈</span>
        </div>
      </div>
      <div class="nav-bottom">
        <div class="nav-icon" title="设置">
          <el-icon :size="20"><Setting /></el-icon>
        </div>
      </div>
    </nav>

    <!-- ========== 消息模式 ========== -->
    <!-- 会话列表 -->
    <aside class="im-sidebar" v-if="navActive === 'chat'">
      <div class="sidebar-top">
        <div class="sidebar-header">
          <h2 class="sidebar-title">消息</h2>
          <div class="sidebar-actions">
            <el-tooltip content="发起群聊" placement="bottom">
              <span class="action-btn" @click="showCreateGroup = true"><el-icon :size="16"><Plus /></el-icon></span>
            </el-tooltip>
          </div>
        </div>
        <div class="sidebar-search">
          <el-input v-model="searchText" placeholder="搜索联系人、群组" :prefix-icon="SearchIcon" clearable class="search-input" />
        </div>
        <div class="sidebar-tabs">
          <button v-for="tab in tabs" :key="tab.key" class="tab-btn" :class="{ active: activeTab === tab.key }" @click="switchTab(tab.key)">
            {{ tab.label }}
            <span v-if="tab.count" class="tab-count">{{ tab.count }}</span>
          </button>
        </div>
      </div>
      <div class="sidebar-list">
        <div
          v-for="conv in filteredConversations"
          :key="conv.id"
          class="conv-item"
          :class="{ active: currentConv?.id === conv.id, pinned: conv.pinned, muted: conv.muted }"
          @click="selectConv(conv)"
          @contextmenu.prevent="openContextMenu($event, conv)"
        >
          <div class="conv-avatar-box">
            <el-avatar :size="42" :style="{ background: conv.color }">{{ conv.name.slice(0, 1) }}</el-avatar>
            <span v-if="conv.isGroup" class="group-flag"><el-icon :size="8"><UserFilled /></el-icon></span>
          </div>
          <div class="conv-detail">
            <div class="conv-row1">
              <span class="conv-name">
                <el-icon v-if="conv.pinned" :size="12" class="pin-icon"><Top /></el-icon>
                {{ conv.name }}
              </span>
              <span class="conv-time">{{ fmtTime(conv.lastTime) }}</span>
            </div>
            <div class="conv-row2">
              <span class="conv-msg">
                <el-icon v-if="conv.muted" :size="12" class="mute-icon"><MuteNotification /></el-icon>
                <span v-if="hasAtMe(conv.lastMsg)" class="conv-at-tag">[有人@你]</span>
                <el-icon v-if="lastMsgHasImage(conv.lastMsg)" :size="12"><PictureFilled /></el-icon>
                {{ formatLastMsg(conv.lastMsg) }}
              </span>
              <span v-if="conv.unread > 0 && !conv.muted" class="conv-badge">{{ conv.unread > 99 ? '99+' : conv.unread }}</span>
              <span v-else-if="conv.unread > 0 && conv.muted" class="conv-badge-muted"></span>
            </div>
          </div>
        </div>
      </div>
    </aside>

    <!-- 聊天主区域 -->
    <main class="im-main" v-if="navActive === 'chat' && currentConv">
      <header class="main-header">
        <div class="header-info">
          <h3 class="header-name" @click="currentConv.isGroup && (showGroupDetail = !showGroupDetail)" :class="{ clickable: currentConv.isGroup }">{{ currentConv.name }}</h3>
          <span v-if="currentConv.isGroup" class="header-member" @click="showGroupDetail = !showGroupDetail">{{ currentConv.memberCount }} 位成员</span>
          <span v-else class="header-status online">在线</span>
        </div>
        <div class="header-ops">
          <el-tooltip content="搜索聊天记录" placement="bottom">
            <span class="op-btn"><el-icon :size="18"><Search /></el-icon></span>
          </el-tooltip>
          <el-tooltip content="通话" placement="bottom">
            <span class="op-btn"><el-icon :size="18"><Phone /></el-icon></span>
          </el-tooltip>
          <el-tooltip content="更多" placement="bottom">
            <span class="op-btn" @click.stop="openGroupDetail"><el-icon :size="18"><MoreFilled /></el-icon></span>
          </el-tooltip>
        </div>
      </header>
      <!-- 正在输入指示器 -->
      <Transition name="at-fade">
        <div v-if="typingVisible && !currentConv.isGroup" class="typing-indicator">
          <span class="typing-dot"></span><span class="typing-dot"></span><span class="typing-dot"></span>
          <span class="typing-text">对方正在输入...</span>
        </div>
      </Transition>

      <section class="main-body" ref="chatBodyRef">
        <template v-for="(msg, idx) in messages" :key="msg.id">
          <div v-if="showTimeLine(idx)" class="time-line"><span>{{ fmtMsgFull(msg.time) }}</span></div>
          <!-- 撤回提示 -->
          <div v-if="msg.contentType === 'recall'" class="msg-recall-tip">
            <span>{{ msg.content }}</span>
          </div>
          <div v-else class="msg-item" :class="{ self: msg.isSelf }" @contextmenu.prevent="openMsgContextMenu($event, msg)">
            <el-avatar
              :size="34"
              :style="{ background: msg.avatarColor, cursor: 'pointer' }"
              class="msg-face"
              @click.stop="showProfile($event, msg.senderId || msg.sender)"
            >{{ msg.sender.slice(0, 1) }}</el-avatar>
            <div class="msg-box">
              <span v-if="!msg.isSelf" class="msg-who">{{ msg.sender }}</span>
              <div class="msg-text" :class="msg.isSelf ? 'text-mine' : 'text-other'">
                <img v-if="msg.contentType === 'image'" :src="msg.content" class="msg-image" @click.stop="openImageViewer(msg.content)" />
                <template v-else-if="msg.contentType === 'mixed'">
                  <template v-for="(part, pi) in parseMixed(msg.content)" :key="pi">
                    <p v-if="part.type === 'text'" class="mixed-text">{{ part.value }}</p>
                    <img v-else-if="part.type === 'image'" :src="toDisplayUrl(part.value, 'image')" class="msg-image" @click.stop="openImageViewer(toDisplayUrl(part.value, 'image'))" />
                  </template>
                </template>
                <template v-else><span v-html="renderAtHighlight(msg.content)"></span></template>
              </div>
              <span class="msg-read-status" v-if="msg.isSelf">{{ msg.isRead ? '已读' : '未读' }}</span>
              <!-- 引用消息条（气泡下方） -->
              <div v-if="msg.replyTo" class="msg-reply-ref" @click.stop="scrollToReplyMsg(msg.replyTo)">
                <div class="reply-ref-line"></div>
                <div class="reply-ref-body">
                  <span class="reply-ref-sender">{{ msg.replyTo.sender }}:</span>
                  <img v-if="isImageContent(msg.replyTo.content)" :src="msg.replyTo.content" class="reply-ref-img" />
                  <span v-else class="reply-ref-text">{{ msg.replyTo.content?.slice(0, 50) }}</span>
                </div>
              </div>
              <!-- 消息操作纯右键，不显示 hover 按钮 -->
            </div>
          </div>
        </template>
      </section>

      <footer class="main-footer">
        <!-- @提及弹窗（紧贴光标位置，飞书风格） -->
        <Transition name="at-fade">
          <div v-if="showAtPopup" class="at-popup" :style="atPopupStyle" @click.stop>
            <div class="at-popup-item at-popup-all" @click="selectAtAll" @mouseenter="atHoverIdx = -1" :class="{ hover: atHoverIdx === -1 }">
              <div class="at-avatar all-avatar">@</div>
              <div class="at-info">
                <span class="at-name">所有人</span>
                <span class="at-dept">通知全体成员</span>
              </div>
            </div>
            <div class="at-popup-list">
              <div v-for="(u, idx) in filteredAtMembers" :key="u.userId"
                class="at-popup-item" :class="{ hover: atHoverIdx === idx }"
                @click="selectAtUser(u)" @mouseenter="atHoverIdx = idx">
                <div class="at-avatar" :style="{ background: getColorById(u.userId) }">
                  {{ (u.nickName || u.userName || '?').slice(0,1) }}
                </div>
                <div class="at-info">
                  <span class="at-name">{{ u.nickName || u.userName }}</span>
                  <span class="at-dept">{{ u.dept?.deptName || '' }}</span>
                </div>
              </div>
              <div v-if="filteredAtMembers.length === 0" class="at-popup-empty">无匹配成员</div>
            </div>
          </div>
        </Transition>
        <!-- 引用回复预览条（输入框内部上方） -->
        <div v-if="replyingMsg" class="reply-bar">
          <div class="reply-bar-left"></div>
          <div class="reply-content">
            <span class="reply-label">{{ replyingMsg.sender }}</span>
            <span class="reply-text" v-if="replyingMsg.contentType === 'image' || isImageContent(replyingMsg.content)">[图片]</span>
            <span class="reply-text" v-else>{{ replyingMsg.content?.slice(0, 60) }}</span>
          </div>
          <span class="reply-close" @click="cancelReply">✕</span>
        </div>
        <div class="ft-toolbar">
          <el-tooltip content="表情" placement="top">
            <span class="tool-btn" @click.stop="toggleEmojiPanel"><el-icon :size="18"><ChatDotRound /></el-icon></span>
          </el-tooltip>
          <el-tooltip content="发送图片" placement="top">
            <span class="tool-btn" @click="triggerImageUpload"><el-icon :size="18"><PictureFilled /></el-icon></span>
          </el-tooltip>
          <el-tooltip content="发送文件" placement="top">
            <span class="tool-btn"><el-icon :size="18"><FolderOpened /></el-icon></span>
          </el-tooltip>
          <el-tooltip content="语音消息" placement="top">
            <span class="tool-btn"><el-icon :size="18"><Microphone /></el-icon></span>
          </el-tooltip>
          <el-tooltip content="视频通话" placement="top">
            <span class="tool-btn"><el-icon :size="18"><VideoCamera /></el-icon></span>
          </el-tooltip>
        </div>
        <input ref="imageInputRef" type="file" accept="image/*" multiple style="display:none" @change="handleImageSelected" />
        <div class="ft-editor">
          <div
            ref="editorRef"
            class="editor-area"
            contenteditable="true"
            @keydown="onEditorKeydown"
            @paste="handlePaste"
            @input="onEditorInput"
            @focus="editorFocused = true"
            @blur="editorFocused = false"
          ></div>
          <span v-if="!editorHasContent && !editorFocused" class="editor-placeholder">输入消息，Enter 发送...</span>
        </div>
        <div class="ft-bottom">
          <span class="ft-hint">Enter 发送 / Shift+Enter 换行 / 可粘贴图片</span>
          <button class="btn-send" :class="{ disabled: !canSend }" :disabled="!canSend" @click="send">发 送</button>
        </div>
      </footer>
    </main>

    <!-- 空状态 -->
    <main class="im-main im-main--empty" v-else-if="navActive === 'chat'">
      <div class="empty-box">
        <el-icon :size="72" color="#d4d7de"><ChatDotRound /></el-icon>
        <p class="empty-title">欢迎使用即时通讯</p>
        <p class="empty-desc">选择左侧联系人或群组开始聊天</p>
      </div>
    </main>

    <!-- ========== 通讯录模式 ========== -->
    <aside class="im-sidebar" v-if="navActive === 'contact'">
      <div class="sidebar-top">
        <div class="sidebar-header">
          <h2 class="sidebar-title">通讯录</h2>
        </div>
        <div class="sidebar-search">
          <el-input v-model="contactSearch" placeholder="搜索部门或人员" :prefix-icon="SearchIcon" clearable class="search-input" />
        </div>
      </div>
      <div class="sidebar-list">
        <div v-for="dept in filteredDeptTree" :key="dept.id" class="dept-group">
          <div class="dept-header" @click="dept.expanded = !dept.expanded">
            <el-icon :size="12" :class="{ 'dept-arrow-expanded': dept.expanded }"><Top /></el-icon>
            <span class="dept-name-text">{{ dept.label }}</span>
            <span class="dept-count">{{ dept.users?.length || 0 }}</span>
          </div>
          <div v-if="dept.expanded" class="dept-members">
            <div v-for="user in dept.users" :key="user.userId" class="contact-item" @click="startChatWithUser(user)">
              <el-avatar :size="36" :style="{ background: getColorById(user.userId) }">{{ (user.nickName || user.userName || '').slice(0,1) }}</el-avatar>
              <div class="contact-info">
                <span class="contact-name">{{ user.nickName || user.userName }}</span>
                <span class="contact-dept">{{ user.dept?.deptName || '' }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </aside>
    <main class="im-main im-main--empty" v-if="navActive === 'contact'">
      <div class="empty-box">
        <el-icon :size="72" color="#d4d7de"><User /></el-icon>
        <p class="empty-title">组织通讯录</p>
        <p class="empty-desc">选择左侧部门和人员发起会话</p>
      </div>
    </main>

    <!-- ========== 讨论圈模式 ========== -->
    <main class="im-main moment-main" v-if="navActive === 'moment'">
      <header class="main-header">
        <div class="header-info"><h3 class="header-name">讨论圈</h3></div>
      </header>
      <section class="moment-body">
        <!-- 发布框 -->
        <div class="moment-publish">
          <el-avatar :size="38" :style="{ background: '#3370ff' }">{{ myProfile.name.slice(0,1) }}</el-avatar>
          <div class="moment-publish-box">
            <textarea v-model="momentInput" class="moment-textarea" placeholder="分享你的想法..." rows="3"></textarea>
            <div class="moment-publish-footer">
              <button class="btn-send" :class="{ disabled: !momentInput.trim() }" :disabled="!momentInput.trim()" @click="publishNewMoment">发 布</button>
            </div>
          </div>
        </div>
        <!-- 动态列表 -->
        <div v-for="m in momentList" :key="m.id" class="moment-card">
          <div class="moment-card-header">
            <el-avatar :size="38" :style="{ background: getColorById(m.userId) }">{{ (m.userName || '').slice(0,1) }}</el-avatar>
            <div class="moment-card-user">
              <span class="moment-user-name">{{ m.userName }}</span>
              <span class="moment-user-dept">{{ m.deptName }}</span>
            </div>
            <span class="moment-time">{{ fmtTime(m.createTime) }}</span>
          </div>
          <div class="moment-card-content">{{ m.content }}</div>
          <div v-if="m.images && m.images.length" class="moment-card-images">
            <img v-for="(img, idx) in m.images" :key="idx" :src="img" class="moment-img" />
          </div>
          <div class="moment-card-actions">
            <span class="moment-action" :class="{ liked: m.liked }" @click="doToggleLike(m)">
              <el-icon :size="14"><Star /></el-icon> {{ m.likeCount || 0 }}
            </span>
            <span class="moment-action" @click="m.showCommentInput = !m.showCommentInput">
              <el-icon :size="14"><ChatDotRound /></el-icon> {{ m.commentCount || 0 }}
            </span>
          </div>
          <!-- 点赞用户 -->
          <div v-if="m.likeUsers && m.likeUsers.length" class="moment-likes">
            <el-icon :size="12"><Star /></el-icon>
            <span>{{ m.likeUsers.join('、') }}</span>
          </div>
          <!-- 评论列表 -->
          <div v-if="m.comments && m.comments.length" class="moment-comments">
            <div v-for="c in m.comments" :key="c.id" class="moment-comment-item">
              <span class="comment-author">{{ c.userName }}</span>
              <span v-if="c.replyToName" class="comment-reply"> 回复 <span class="comment-author">{{ c.replyToName }}</span></span>
              <span class="comment-text">：{{ c.content }}</span>
            </div>
          </div>
          <!-- 评论输入 -->
          <div v-if="m.showCommentInput" class="moment-comment-input">
            <el-input v-model="m.commentText" placeholder="写评论..." size="small" @keydown.enter.prevent="doComment(m)" />
          </div>
        </div>
        <div v-if="momentList.length === 0" class="moment-empty">暂无动态</div>
      </section>
    </main>

    <!-- 右键菜单（会话列表） -->
    <Teleport to="body">
      <div v-if="ctxMenu.visible" class="ctx-menu" :style="{ left: ctxMenu.x + 'px', top: ctxMenu.y + 'px' }">
        <div class="ctx-item" @click="ctxAction('pin')">
          <el-icon :size="14"><Top /></el-icon>
          <span>{{ ctxMenu.conv?.pinned ? '取消置顶' : '置顶会话' }}</span>
        </div>
        <div class="ctx-item" @click="ctxAction('mute')">
          <el-icon :size="14"><MuteNotification /></el-icon>
          <span>{{ ctxMenu.conv?.muted ? '取消免打扰' : '消息免打扰' }}</span>
        </div>
        <div class="ctx-item" @click="ctxAction('read')">
          <el-icon :size="14"><Check /></el-icon>
          <span>标为已读</span>
        </div>
        <div class="ctx-item" @click="ctxAction('hide')">
          <el-icon :size="14"><Hide /></el-icon>
          <span>折叠会话</span>
        </div>
        <div class="ctx-divider"></div>
        <div class="ctx-item ctx-danger" @click="ctxAction('delete')">
          <el-icon :size="14"><Delete /></el-icon>
          <span>删除会话</span>
        </div>
      </div>
    </Teleport>

    <!-- 右键菜单（消息操作） -->
    <Teleport to="body">
      <div v-if="msgCtxMenu.visible" class="ctx-menu" :style="{ left: msgCtxMenu.x + 'px', top: msgCtxMenu.y + 'px' }">
        <div class="ctx-item" @click="msgCtxAction('reply')">
          <el-icon :size="14"><ChatDotRound /></el-icon>
          <span>引用回复</span>
        </div>
        <div class="ctx-item" @click="msgCtxAction('copy')">
          <el-icon :size="14"><DocumentCopy /></el-icon>
          <span>复制</span>
        </div>
        <div class="ctx-item" @click="msgCtxAction('forward')">
          <el-icon :size="14"><Promotion /></el-icon>
          <span>转发</span>
        </div>
        <div class="ctx-divider"></div>
        <div v-if="msgCtxMenu.msg?.isSelf" class="ctx-item" @click="msgCtxAction('recall')">
          <el-icon :size="14"><RefreshLeft /></el-icon>
          <span>撤回</span>
        </div>
        <div class="ctx-item ctx-danger" @click="msgCtxAction('delete')">
          <el-icon :size="14"><Delete /></el-icon>
          <span>删除</span>
        </div>
      </div>
    </Teleport>

    <!-- 用户名片悬浮卡片 -->
    <Teleport to="body">
      <div v-if="profileCard.visible" class="profile-card" :style="profileCardStyle" @click.stop>
        <div class="profile-card-top" :style="{ background: profileCard.user?.color || '#3370ff' }">
          <el-avatar :size="48" :style="{ background: 'rgba(255,255,255,0.25)', fontSize: '18px', color: '#fff' }">
            {{ profileCard.user?.name?.slice(0,1) }}
          </el-avatar>
          <div class="profile-card-base">
            <h3 class="profile-name">{{ profileCard.user?.name }}</h3>
            <span class="profile-title">{{ profileCard.user?.jobTitle }}</span>
          </div>
          <button class="profile-close" @click="profileCard.visible = false">✕</button>
        </div>
        <div class="profile-card-body">
          <div class="profile-row" v-if="profileCardGroupNickname">
            <span class="profile-label">群昵称</span>
            <span class="profile-value">{{ profileCardGroupNickname }}</span>
          </div>
          <div class="profile-row">
            <span class="profile-label">部门</span>
            <span class="profile-value">{{ profileCard.user?.department }}</span>
          </div>
          <div class="profile-row">
            <span class="profile-label">职位</span>
            <span class="profile-value">{{ profileCard.user?.position }}</span>
          </div>
          <div class="profile-row">
            <span class="profile-label">手机</span>
            <span class="profile-value">{{ profileCard.user?.phone }}</span>
          </div>
          <div class="profile-row">
            <span class="profile-label">邮箱</span>
            <span class="profile-value">{{ profileCard.user?.email }}</span>
          </div>
          <div class="profile-row">
            <span class="profile-label">工号</span>
            <span class="profile-value">{{ profileCard.user?.employeeId }}</span>
          </div>
        </div>
        <div class="profile-card-footer">
          <button class="profile-btn" @click="profileCard.visible = false">发消息</button>
        </div>
      </div>
    </Teleport>

    <!-- 图片预览 Viewer -->
    <Teleport to="body">
      <el-image-viewer
        v-if="imageViewer.visible"
        :url-list="imageViewer.urlList"
        :initial-index="imageViewer.index"
        @close="imageViewer.visible = false"
        teleported
      />
    </Teleport>

    <!-- 发起群聊弹窗 -->
    <CreateGroupDialog v-model="showCreateGroup" @created="onGroupCreated" />

    <!-- 群详情浮层（覆盖聊天区右侧一部分，不挤压布局） -->
    <GroupDetailDrawer v-if="currentConv?.isGroup" v-model="showGroupDetail"
      :session-id="currentConv?.id" :muted="currentConv?.muted" :pinned="currentConv?.pinned"
      @updated="loadSessions" @quit="onGroupQuit"
      @invite="showInviteMember = true"
      @show-profile="showProfile"
      @update:muted="onGroupDrawerMuteChange"
      @update:pinned="onGroupDrawerPinChange" />

    <!-- 添加群成员弹窗 -->
    <InviteMemberDialog v-model="showInviteMember" :session-id="currentConv?.id" @invited="loadSessions" />

    <!-- 消息转发弹窗 -->
    <Teleport to="body">
      <Transition name="drawer-fade">
        <div v-if="showForwardDialog" class="forward-mask" @click.self="showForwardDialog = false">
          <div class="forward-dialog">
            <div class="forward-header">
              <h3 class="forward-title">转发到</h3>
              <span class="forward-close" @click="showForwardDialog = false">✕</span>
            </div>
            <div class="forward-list">
              <div v-for="conv in conversations" :key="conv.id" class="forward-item" @click="doForward(conv)">
                <el-avatar :size="36" :style="{ background: conv.color, borderRadius: '6px' }">{{ conv.name.slice(0,1) }}</el-avatar>
                <span class="forward-name">{{ conv.name }}</span>
              </div>
              <div v-if="conversations.length === 0" class="forward-empty">暂无会话</div>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>

    <!-- Emoji 表情面板 -->
    <Teleport to="body">
      <Transition name="at-fade">
        <div v-if="showEmojiPanel" class="emoji-panel" :style="emojiPanelStyle" @click.stop>
          <div class="emoji-grid">
            <span v-for="em in emojiList" :key="em" class="emoji-item" @click="insertEmoji(em)">{{ em }}</span>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, nextTick, onMounted, onUnmounted, markRaw } from 'vue'
import {
  ChatDotRound, User, Setting, Plus, Search, Search as SearchIcon,
  MoreFilled, UserFilled, Star, Phone, Top, Check, Hide, Delete,
  PictureFilled, FolderOpened, Microphone, VideoCamera, MuteNotification,
  DocumentCopy, Promotion, RefreshLeft
} from '@element-plus/icons-vue'
import { Client } from '@stomp/stompjs'
import { ElMessage, ElImageViewer } from 'element-plus'
import { getSessionList, sendMessage as apiSendMessage, getMessageHistory, markRead, recallMessage as apiRecallMessage, getMomentList, publishMoment, toggleMomentLike, addMomentComment, uploadFile } from '@/api/im/index'
import { getToken } from '@/utils/auth'
import useUserStore from '@/store/modules/user'
import { listDept } from '@/api/system/dept'
import { listUser } from '@/api/system/user'
import CreateGroupDialog from './CreateGroupDialog.vue'
import GroupDetailDrawer from './GroupDetailDrawer.vue'
import InviteMemberDialog from './InviteMemberDialog.vue'

// ====== 类型 ======
interface UserProfile {
  id: string; name: string; color: string
  department: string; position: string; jobTitle: string
  phone: string; email: string; employeeId: string
}

interface Conv {
  id: number; name: string; color: string; isGroup: boolean
  memberCount?: number; unread: number; lastMsg: string; lastTime: string
  pinned: boolean; muted: boolean
}

interface Msg {
  id: number | string; sender: string; avatarColor: string
  content: string; time: string; isSelf: boolean; isRead: boolean
  senderId?: number; contentType?: string
  replyTo?: { sender: string; content: string; msgId?: number }
}

// ====== 用户信息 ======
const COLORS = ['#3370ff','#f77234','#7b61ff','#00b578','#f5317f','#14c9c9','#597ef7','#faad14']
const userStore = useUserStore()

const myProfile = computed<UserProfile>(() => ({
  id: String(userStore.id),
  name: userStore.nickName || userStore.name || '我',
  color: '#3370ff',
  department: userStore.deptName || '',
  position: '',
  jobTitle: userStore.deptName || '',
  phone: '',
  email: '',
  employeeId: ''
}))

const tools = [
  { icon: markRaw(PictureFilled), title: '发送图片' },
  { icon: markRaw(FolderOpened), title: '发送文件' },
  { icon: markRaw(Microphone), title: '语音消息' },
  { icon: markRaw(VideoCamera), title: '视频通话' },
]

/** 根据会话ID生成一个稳定的颜色 */
function getColorById(id: number): string {
  return COLORS[id % COLORS.length]
}

/** 将用户名（userName）映射为昵称（nickName），未找到则原样返回 */
function resolveNickName(userName: string): string {
  // 当前用户
  if (userName === userStore.name) {
    return userStore.nickName || userName
  }
  // 从通讯录查找
  for (const dept of deptTree.value) {
    const user = dept.users.find((u: any) => u.userName === userName)
    if (user && user.nickName) {
      return user.nickName
    }
  }
  return userName
}

// ====== 状态 ======
const searchText = ref('')
const activeTab = ref('all')
const conversations = ref<Conv[]>([])
const allMsgs = ref<Record<number, Msg[]>>({})
const currentConv = ref<Conv | null>(null)
const inputText = ref('')
const editorRef = ref<HTMLDivElement>()
const editorHasContent = ref(false)
const editorFocused = ref(false)
// pendingImages：暂存在编辑器中的图片文件（key=imgId, value=File）
const pendingImages = ref<Map<string, File>>(new Map())
const canSend = computed(() => editorHasContent.value)
const chatBodyRef = ref<HTMLElement>()
const unreadSnapshot = ref<number[]>([])
let stompClient: Client | null = null

// 右键菜单
const ctxMenu = reactive({ visible: false, x: 0, y: 0, conv: null as Conv | null })

// 名片卡片
const profileCard = reactive({ visible: false, user: null as UserProfile | null, x: 0, y: 0 })

const profileCardStyle = computed(() => {
  // 卡片宽 320，高约 340，确保不超出视口
  let left = profileCard.x + 10
  let top = profileCard.y
  const cardW = 320, cardH = 340
  if (left + cardW > window.innerWidth) left = profileCard.x - cardW - 10
  if (top + cardH > window.innerHeight) top = window.innerHeight - cardH - 10
  if (top < 10) top = 10
  return { left: left + 'px', top: top + 'px' }
})

/** 名片中显示群昵称：如果当前是群聊，从聊天消息中查找该用户最近的 senderName */
const profileCardGroupNickname = computed(() => {
  if (!currentConv.value?.isGroup || !profileCard.user) return ''
  const uid = Number(profileCard.user.id)
  if (!uid || isNaN(uid)) return ''
  const msgs = allMsgs.value[currentConv.value.id] || []
  // 从最新消息往前找该用户的 senderName
  for (let i = msgs.length - 1; i >= 0; i--) {
    if (msgs[i].senderId === uid) {
      // 如果群昵称和名片姓名不同则显示
      if (msgs[i].sender && msgs[i].sender !== profileCard.user?.name) {
        return msgs[i].sender
      }
      break
    }
  }
  return ''
})

const tabs = computed(() => [
  { key: 'all', label: '全部', count: 0 },
  { key: 'unread', label: '未读', count: conversations.value.filter((c: Conv) => c.unread > 0).length },
  { key: 'group', label: '群组', count: 0 },
])

function switchTab(key: string) {
  activeTab.value = key
  if (key === 'unread') {
    unreadSnapshot.value = conversations.value.filter((c: Conv) => c.unread > 0).map((c: Conv) => c.id)
  } else {
    unreadSnapshot.value = []
  }
}

// ====== 从后端加载会话列表 ======
async function loadSessions() {
  try {
    const res: any = await getSessionList()
    const data = res.data || res.rows || []
    const oldConvs = new Map(conversations.value.map((c: Conv) => [c.id, c]))
    conversations.value = data.map((s: any) => {
      const old = oldConvs.get(s.id)
      return {
        id: s.id,
        name: s.name || '未命名会话',
        color: getColorById(s.id),
        isGroup: s.sessionType === 'group',
        memberCount: s.memberCount,
        unread: s.unreadCount || 0,
        lastMsg: s.lastMessage || '',
        lastTime: s.lastMessageTime || s.updateTime || s.createTime || '',
        pinned: old?.pinned || false,
        muted: old?.muted || false,
      }
    })
    // 如果有会话且当前没选中，自动选第一个
    restoreConvSettings()
    // 若当前会话仍存在，用最新数据替换引用，保持 memberCount 等字段同步
    if (currentConv.value) {
      const updated = conversations.value.find((c: Conv) => c.id === currentConv.value!.id)
      if (updated) currentConv.value = updated
    }
    if (conversations.value.length > 0 && !currentConv.value) {
      selectConv(conversations.value[0])
    }
  } catch (e) {
    console.error('加载会话列表失败', e)
  }
}

// ====== 加载消息历史 ======

/** 如果是 MinIO 内网地址，转为通过网关代理的可访问地址 */
function toDisplayUrl(content: string, contentType: string): string {
  if (contentType === 'image' && content && content.startsWith('http')) {
    const base = import.meta.env.VITE_APP_BASE_API || '/dev-api'
    return base + '/file/download?fileUrl=' + encodeURIComponent(content)
  }
  return content
}

/** 解析 mixed 类型消息的 JSON content */
function parseMixed(content: string): Array<{type: string; value: string}> {
  try {
    return JSON.parse(content)
  } catch {
    return [{ type: 'text', value: content }]
  }
}

/** 判断 mixed JSON 内容 */
function tryParseMixedParts(raw: string): Array<{type: string; value: string}> | null {
  if (!raw || raw[0] !== '[' || !raw.includes('"type"')) return null
  try {
    const parts = JSON.parse(raw)
    return Array.isArray(parts) ? parts : null
  } catch {
    return null
  }
}

/** 会话列表：最后一条消息是否包含图片 */
function lastMsgHasImage(raw: string): boolean {
  if (!raw) return false
  if (raw === '[图片]' || raw.startsWith('http')) return true
  const parts = tryParseMixedParts(raw)
  return !!parts && parts.some(p => p.type === 'image')
}

/** 会话列表：把原始 content（含 mixed JSON）格式化为可读摘要 */
function formatLastMsg(raw: string): string {
  if (!raw) return ''
  if (raw === '[图片]' || raw.startsWith('http')) return '[图片]'
  const parts = tryParseMixedParts(raw)
  if (parts) {
    const text = parts.filter(p => p.type === 'text').map(p => p.value).join(' ').trim()
    return text || '[图片]'
  }
  return raw
}

async function loadMessages(sessionId: number) {
  try {
    const res: any = await getMessageHistory({ sessionId, size: 50 })
    const data = res.data || res.rows || []
    const currentUserId = Number(userStore.id)
    const msgs = data.map((m: any) => {
      // 优先从 replyMsg 获取引用，兜底从 extra 中解析
      let replyTo: any = undefined
      if (m.replyMsg) {
        replyTo = { sender: resolveNickName(m.replyMsg.senderName || ''), content: m.replyMsg.content || '', msgId: m.replyMsg.id }
      } else if (m.extra) {
        try {
          const extraObj = JSON.parse(m.extra)
          if (extraObj.replyTo) replyTo = extraObj.replyTo
        } catch {}
      }
      return {
        id: m.id,
        sender: resolveNickName(m.senderName || '未知'),
        avatarColor: m.senderId === currentUserId ? '#07c160' : getColorById(m.senderId || 0),
        content: toDisplayUrl(m.content || '', m.contentType || 'text'),
        contentType: m.contentType || 'text',
        time: m.createTime || '',
        isSelf: m.senderId === currentUserId,
        isRead: true,
        senderId: m.senderId,
        replyTo,
      }
    })
    // 后端按ID倒序返回（最新在前），前端翻转为正序（最旧在前）
    msgs.reverse()
    allMsgs.value[sessionId] = msgs
  } catch (e) {
    console.error('加载消息历史失败', e)
    allMsgs.value[sessionId] = []
  }
}

// ====== WebSocket 连接 ======
function connectWebSocket() {
  const token = getToken()
  if (!token || !userStore.id) return

  const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  const wsUrl = `${wsProtocol}//${window.location.host}/ws/im`

  stompClient = new Client({
    brokerURL: wsUrl,
    connectHeaders: {
      token: token,
      userId: String(userStore.id),
      username: userStore.name || '',
      tenantId: '0',
    },
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      // 订阅个人消息队列
      stompClient?.subscribe('/user/queue/messages', (frame) => {
        try {
          const msg = JSON.parse(frame.body)
          handleIncomingMessage(msg)
        } catch (e) {
          console.error('解析 WebSocket 消息失败', e)
        }
      })
      // 订阅 typing 状态
      stompClient?.subscribe('/user/queue/typing', (frame) => {
        try {
          const msg = JSON.parse(frame.body)
          handleTypingNotification(msg)
        } catch {}
      })
    },
    onStompError: (frame) => {
      console.error('STOMP 错误', frame.headers['message'])
    },
  })
  stompClient.activate()
}

function handleIncomingMessage(msg: any) {
  const sessionId = msg.sessionId
  const currentUserId = Number(userStore.id)

  // 处理撤回通知
  if (msg.contentType === 'recall') {
    const msgs = allMsgs.value[sessionId]
    if (msgs) {
      const idx = msgs.findIndex((m: Msg) => m.id === msg.id)
      if (idx >= 0) {
        const isMine = msgs[idx].isSelf
        msgs.splice(idx, 1, {
          id: msg.id,
          sender: '',
          avatarColor: '',
          content: isMine ? '你撤回了一条消息' : `${msg.senderName || '对方'} 撤回了一条消息`,
          contentType: 'recall',
          time: msg.createTime || msgs[idx].time,
          isSelf: false,
          isRead: true,
        } as any)
      }
    }
    return
  }

  // 忽略自己发的消息（已通过 sendTextContent 本地添加）
  if (msg.senderId === currentUserId) {
    // 只更新 tempMsg 的正式 ID（如果匹配）
    const msgs = allMsgs.value[sessionId]
    if (msgs) {
      const tempMsg = msgs.find((m: Msg) => typeof m.id === 'string' && (m.id as string).startsWith('temp-') && m.content === toDisplayUrl(msg.content || '', msg.contentType || 'text'))
      if (tempMsg) {
        tempMsg.id = msg.id
        tempMsg.isRead = true
      }
    }
    return
  }

  const newMsg: Msg = {
    id: msg.id,
    sender: resolveNickName(msg.senderName || '未知'),
    avatarColor: getColorById(msg.senderId || 0),
    content: toDisplayUrl(msg.content || '', msg.contentType || 'text'),
    contentType: msg.contentType || 'text',
    time: msg.createTime || new Date().toISOString(),
    isSelf: false,
    isRead: false,
    senderId: msg.senderId,
    replyTo: msg.replyMsg ? { sender: resolveNickName(msg.replyMsg.senderName || ''), content: msg.replyMsg.content || '', msgId: msg.replyMsg.id } : undefined,
  }

  // 追加到对应会话消息列表
  if (!allMsgs.value[sessionId]) {
    allMsgs.value[sessionId] = []
  }
  allMsgs.value[sessionId].push(newMsg)

  // 更新会话列表的最后一条消息
  const conv = conversations.value.find((c: Conv) => c.id === sessionId)
  if (conv) {
    conv.lastMsg = (msg.contentType === 'image') ? '[图片]' : (msg.contentType === 'mixed' ? formatLastMsg(msg.content || '') : (msg.content || ''))
    conv.lastTime = msg.createTime || new Date().toISOString()
    if (currentConv.value?.id !== sessionId) {
      conv.unread += 1
    }
  } else {
    // 新会话，重新加载列表
    loadSessions()
  }

  // 如果当前打开的就是这个会话，自动滚到底部
  if (currentConv.value?.id === sessionId) {
    nextTick(scrollEnd)
  }
}

onMounted(async () => {
  await loadSessions()
  connectWebSocket()
  // 预加载通讯录以支持昵称映射和名片展示
  loadContacts()
  // 每5秒轮询当前会话的新消息（WebSocket fallback）
  pollTimer = setInterval(pollNewMessages, 5000)
  // 每15秒刷新会话列表未读数
  sessionPollTimer = setInterval(refreshSessionUnread, 15000)
  // 全局 ESC 键关闭浮层
  document.addEventListener('keydown', onGlobalEsc)
})

let pollTimer: ReturnType<typeof setInterval> | null = null
let sessionPollTimer: ReturnType<typeof setInterval> | null = null

async function refreshSessionUnread() {
  try {
    const res: any = await getSessionList()
    const data = res.data || res.rows || []
    // 更新已有会话的未读数（不覆盖整个列表以保留选中状态）
    for (const s of data) {
      const conv = conversations.value.find((c: Conv) => c.id === s.id)
      if (conv) {
        // 如果是当前打开的会话不更新未读数
        if (currentConv.value?.id !== conv.id) {
          conv.unread = s.unreadCount || 0
        }
        conv.lastMsg = s.lastMessage || conv.lastMsg
        conv.lastTime = s.lastMessageTime || s.updateTime || conv.lastTime
      } else {
        // 新会话加入列表
        conversations.value.push({
          id: s.id,
          name: s.name || '未命名会话',
          color: getColorById(s.id),
          isGroup: s.sessionType === 'group',
          unread: s.unreadCount || 0,
          lastMsg: s.lastMessage || '',
          lastTime: s.lastMessageTime || s.updateTime || s.createTime || '',
          pinned: false,
          muted: false,
        })
      }
    }
  } catch (e) {
    // 静默
  }
}

async function pollNewMessages() {
  if (!currentConv.value) return
  const sessionId = currentConv.value.id
  const msgs = allMsgs.value[sessionId]
  if (!msgs) return
  // 找到最后一条消息的ID，拉取之后的新消息
  const lastId = msgs.length > 0 ? msgs[msgs.length - 1].id : null
  if (!lastId || typeof lastId !== 'number') return
  try {
    const res: any = await getMessageHistory({ sessionId, size: 20 })
    const data = res.data || res.rows || []
    const currentUserId = Number(userStore.id)
    // 过滤出ID大于本地最后一条的新消息
    const newMsgs = data.filter((m: any) => m.id > (lastId as number))
    if (newMsgs.length > 0) {
      // 按ID正序插入
      newMsgs.sort((a: any, b: any) => a.id - b.id)
      for (const m of newMsgs) {
        msgs.push({
          id: m.id,
          sender: resolveNickName(m.senderName || '未知'),
          avatarColor: m.senderId === currentUserId ? '#07c160' : getColorById(m.senderId || 0),
          content: toDisplayUrl(m.content || '', m.contentType || 'text'),
          contentType: m.contentType || 'text',
          time: m.createTime || '',
          isSelf: m.senderId === currentUserId,
          isRead: true,
          senderId: m.senderId,
          replyTo: m.replyMsg ? { sender: resolveNickName(m.replyMsg.senderName || ''), content: m.replyMsg.content || '', msgId: m.replyMsg.id } : undefined,
        })
      }
      // 更新会话的最后一条消息
      const lastNew = newMsgs[newMsgs.length - 1]
      const conv = currentConv.value
      if (conv) {
        conv.lastMsg = lastNew.content || ''
        conv.lastTime = lastNew.createTime || ''
      }
      nextTick(scrollEnd)
    }
  } catch (e) {
    // 静默失败
  }
}

onUnmounted(() => {
  if (stompClient) {
    stompClient.deactivate()
    stompClient = null
  }
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  if (sessionPollTimer) {
    clearInterval(sessionPollTimer)
    sessionPollTimer = null
  }
  document.removeEventListener('keydown', onGlobalEsc)
})

/** 全局 ESC 关闭：按优先级依次关闭最上层浮层 */
function onGlobalEsc(e: KeyboardEvent) {
  if (e.key !== 'Escape') return
  // 按层级从顶到底依次关闭
  if (showForwardDialog.value) { showForwardDialog.value = false; return }
  if (showInviteMember.value) { showInviteMember.value = false; return }
  if (showCreateGroup.value) { showCreateGroup.value = false; return }
  if (showEmojiPanel.value) { showEmojiPanel.value = false; return }
  if (profileCard.visible) { profileCard.visible = false; return }
  if (ctxMenu.visible) { ctxMenu.visible = false; return }
  if (msgCtxMenu.visible) { msgCtxMenu.visible = false; return }
  if (showGroupDetail.value) { showGroupDetail.value = false; return }
}

// ====== 导航切换 ======
const navActive = ref<'chat' | 'contact' | 'moment'>('chat')

// ====== 通讯录 ======
interface DeptNode {
  id: number; label: string; expanded: boolean
  users: any[]; children?: DeptNode[]
}
const contactSearch = ref('')
const deptTree = ref<DeptNode[]>([])
let contactsLoaded = false

// ====== 发起群聊 ======
const showCreateGroup = ref(false)
function onGroupCreated(session: any) {
  // 刷新会话列表并选中新群
  loadSessions().then(() => {
    if (session && session.id) {
      const conv = conversations.value.find((c: any) => c.id === session.id)
      if (conv) {
        selectConv(conv)
      }
    }
  })
}

// ====== 群详情 ======
const showGroupDetail = ref(false)
const showInviteMember = ref(false)
function openGroupDetail() {
  if (currentConv.value?.isGroup) {
    showGroupDetail.value = true
  }
}
function onGroupQuit() {
  currentConv.value = null
  loadSessions()
}

/** 群详情面板中修改免打扰，同步回会话列表（与右键菜单共用同一份状态与持久化） */
function onGroupDrawerMuteChange(val: boolean) {
  if (!currentConv.value) return
  currentConv.value.muted = val
  saveConvSettings()
}
/** 群详情面板中修改置顶，同步回会话列表 */
function onGroupDrawerPinChange(val: boolean) {
  if (!currentConv.value) return
  currentConv.value.pinned = val
  saveConvSettings()
}

// ====== 聊天记录搜索（暂未实现） ======

// ====== 引用回复 ======
const replyingMsg = ref<any>(null)

// ====== 消息转发 ======
const forwardingMsg = ref<any>(null)
const showForwardDialog = ref(false)

async function doForward(targetConv: Conv) {
  const msg = forwardingMsg.value
  if (!msg || !targetConv) return
  try {
    const payload: any = { sessionId: targetConv.id, contentType: msg.contentType || 'text', content: msg.content }
    await apiSendMessage(payload)
    ElMessage.success(`已转发到 ${targetConv.name}`)
  } catch (e: any) {
    ElMessage.error('转发失败')
  }
  showForwardDialog.value = false
  forwardingMsg.value = null
}

// ====== Emoji 表情面板 ======
const showEmojiPanel = ref(false)
const emojiList = [
  '😀','😁','😂','🤣','😃','😄','😅','😆','😉','😊',
  '😋','😎','😍','😘','🥰','😗','😙','🥲','😚','☺️',
  '🙂','🤗','🤩','🤔','🫡','🤨','😐','😑','😶','🫥',
  '😏','😒','🙄','😬','🤥','😌','😔','😪','🤤','😴',
  '😷','🤒','🤕','🤢','🤧','🥵','🥶','🥴','😵','🤯',
  '🤠','🥳','🥸','😎','🤓','🧐','😕','🫤','😟','🙁',
  '☹️','😮','😯','😲','😳','🥺','🥹','😦','😧','😨',
  '😰','😥','😢','😭','😱','😖','😣','😞','😓','😩',
  '😫','🥱','😤','😡','😠','🤬','👍','👎','👏','🙏',
  '🤝','💪','❤️','🔥','⭐','🎉','💯','✅','❌','⚡',
]

const emojiPanelStyle = ref({ left: '80px', bottom: '200px' })

function toggleEmojiPanel() {
  showEmojiPanel.value = !showEmojiPanel.value
  if (showEmojiPanel.value) {
    // 定位到工具栏上方
    const footer = document.querySelector('.main-footer')
    if (footer) {
      const rect = footer.getBoundingClientRect()
      emojiPanelStyle.value = { left: `${rect.left + 20}px`, bottom: `${window.innerHeight - rect.top + 8}px` }
    }
  }
}

function insertEmoji(emoji: string) {
  const el = editorRef.value
  if (!el) return
  el.focus()
  document.execCommand('insertText', false, emoji)
  nextTick(() => onEditorInput())
  showEmojiPanel.value = false
}

// ====== 正在输入指示器 ======
const typingVisible = ref(false)
let typingTimer: ReturnType<typeof setTimeout> | null = null
let lastTypingSent = 0

/** 收到对方 typing 通知 */
function handleTypingNotification(msg: any) {
  const sessionId = msg.sessionId
  if (currentConv.value?.id !== sessionId) return
  if (msg.senderId === Number(userStore.id)) return
  typingVisible.value = true
  if (typingTimer) clearTimeout(typingTimer)
  typingTimer = setTimeout(() => { typingVisible.value = false }, 3000)
}

/** 自己输入时发送 typing 状态（节流 3 秒） */
function sendTypingStatus() {
  if (!currentConv.value || !stompClient?.connected) return
  const now = Date.now()
  if (now - lastTypingSent < 3000) return
  lastTypingSent = now
  stompClient.publish({
    destination: '/app/typing',
    body: JSON.stringify({ sessionId: currentConv.value.id }),
  })
}
function replyToMsg(msg: any) {
  replyingMsg.value = msg
  nextTick(() => editorRef.value?.focus())
}
function cancelReply() {
  replyingMsg.value = null
}
/** 点击引用卡片时滚动定位到原消息 */
function scrollToReplyMsg(replyTo: any) {
  if (!replyTo || !chatBodyRef.value) return
  // 尝试通过 sender + content 前缀匹配找到原消息在 DOM 中的位置
  const items = chatBodyRef.value.querySelectorAll('.msg-item')
  for (const item of Array.from(items)) {
    const box = item.querySelector('.msg-text')
    if (box && box.textContent?.includes(replyTo.content?.slice(0, 20))) {
      item.scrollIntoView({ behavior: 'smooth', block: 'center' })
      // 闪烁高亮
      item.classList.add('highlight-flash')
      setTimeout(() => item.classList.remove('highlight-flash'), 1500)
      break
    }
  }
}

// ====== @提及 ======
const showAtPopup = ref(false)
const atMembers = ref<any[]>([])
const atFilter = ref('')
const pendingAtList = ref<Array<{ userId: number; userName: string; atType: string }>>([])
const atHoverIdx = ref(-1)

/** @弹窗位置：紧贴光标 */
const atPopupStyle = computed(() => {
  // 默认在输入框左上方弹出
  return { bottom: '100%', left: '12px' }
})
function onAtTrigger() {
  if (!currentConv.value?.isGroup) return
  // 确保通讯录已加载
  if (!contactsLoaded) {
    loadContacts().then(() => {
      populateAtMembers()
      showAtPopup.value = true
    })
  } else {
    populateAtMembers()
    showAtPopup.value = true
  }
  atFilter.value = ''
}

function populateAtMembers() {
  const allUsers: any[] = []
  for (const dept of deptTree.value) {
    for (const u of dept.users) {
      allUsers.push(u)
    }
  }
  atMembers.value = allUsers
}

function selectAtUser(user: any) {
  const name = user.nickName || user.userName
  pendingAtList.value.push({ userId: user.userId, userName: name, atType: 'normal' })
  const el = editorRef.value
  if (el) {
    el.focus()
    // 删除已输入的 @ + filter 文本
    const delCount = atFilter.value.length + 1
    for (let i = 0; i < delCount; i++) {
      document.execCommand('delete', false)
    }
    // 插入 @name 文本
    document.execCommand('insertText', false, `@${name} `)
  }
  showAtPopup.value = false
  atFilter.value = ''
  atHoverIdx.value = -1
  nextTick(() => onEditorInput())
}

function selectAtAll() {
  pendingAtList.value.push({ userId: 0, userName: '所有人', atType: 'all' })
  const el = editorRef.value
  if (el) {
    el.focus()
    const delCount = atFilter.value.length + 1
    for (let i = 0; i < delCount; i++) {
      document.execCommand('delete', false)
    }
    document.execCommand('insertText', false, `@所有人 `)
  }
  showAtPopup.value = false
  atFilter.value = ''
  atHoverIdx.value = -1
  nextTick(() => onEditorInput())
}

const filteredAtMembers = computed(() => {
  const q = atFilter.value.toLowerCase()
  if (!q) return atMembers.value.slice(0, 20)
  return atMembers.value.filter((u: any) =>
    (u.nickName || '').toLowerCase().includes(q) || (u.userName || '').toLowerCase().includes(q)
  ).slice(0, 20)
})

async function loadContacts() {
  if (contactsLoaded) return
  try {
    const [deptRes, userRes]: any[] = await Promise.all([
      listDept({}),
      listUser({ pageNum: 1, pageSize: 999 } as any)
    ])
    const depts: any[] = deptRes.data || deptRes.rows || []
    const users: any[] = userRes.rows || userRes.data || []

    // 构建部门树并挂载用户
    const map = new Map<number, DeptNode>()
    depts.forEach((d: any) => {
      map.set(d.deptId, { id: d.deptId, label: d.deptName, expanded: false, users: [], children: [] })
    })
    // 把用户挂到对应部门
    users.forEach((u: any) => {
      const node = map.get(u.deptId)
      if (node) node.users.push(u)
    })
    // 提取顶层部门（parentId=0 或不在 map 中的父级）
    const roots: DeptNode[] = []
    depts.forEach((d: any) => {
      const node = map.get(d.deptId)!
      const parent = map.get(d.parentId)
      if (parent) {
        parent.children!.push(node)
      } else {
        roots.push(node)
      }
    })
    // 扁平化（只展示叶子部门或有人的部门）
    function flatten(nodes: DeptNode[]): DeptNode[] {
      const result: DeptNode[] = []
      for (const n of nodes) {
        if (n.users.length > 0) result.push(n)
        if (n.children && n.children.length > 0) {
          result.push(...flatten(n.children))
        }
      }
      return result
    }
    deptTree.value = flatten(roots)
    contactsLoaded = true
  } catch (e) {
    console.error('加载通讯录失败', e)
  }
}

const filteredDeptTree = computed(() => {
  const q = contactSearch.value.trim()
  if (!q) return deptTree.value
  return deptTree.value.filter((d: DeptNode) =>
    d.label.includes(q) || d.users.some((u: any) => (u.nickName || u.userName || '').includes(q))
  ).map((d: DeptNode) => ({ ...d, expanded: true }))
})

async function startChatWithUser(user: any) {
  navActive.value = 'chat'
  const targetName = user.nickName || user.userName
  console.log('[IM] startChatWithUser:', targetName, 'userId:', user.userId)

  // 先检查本地是否已有该用户的单聊会话
  const existing = conversations.value.find((c: Conv) => c.name === targetName && !c.isGroup)
  if (existing) {
    console.log('[IM] 找到已有会话:', existing.id, existing.name)
    selectConv(existing)
    return
  }

  // 调用后端创建/复用单聊
  try {
    const { createSingleSession } = await import('@/api/im/index')
    const res: any = await createSingleSession({ targetUserId: user.userId, targetUserName: targetName })
    console.log('[IM] createSingleSession response:', res)
    const session = res.data
    if (session) {
      const newConv: Conv = {
        id: session.id,
        name: session.name || targetName,
        color: getColorById(session.id),
        isGroup: false,
        unread: 0,
        lastMsg: '',
        lastTime: session.createTime || new Date().toISOString(),
        pinned: false,
        muted: false,
      }
      // 加入会话列表（避免重复）
      if (!conversations.value.find((c: Conv) => c.id === newConv.id)) {
        conversations.value.unshift(newConv)
      }
      selectConv(newConv)
    } else {
      console.error('[IM] createSingleSession 返回 session 为空')
    }
  } catch (e) {
    console.error('[IM] 创建单聊会话失败', e)
    ElMessage.error('创建会话失败，请检查 IM 服务是否正常')
  }
}

// ====== 讨论圈 ======
interface MomentItem {
  id: number; userId: number; userName: string; deptId: number; deptName: string
  content: string; images: string[]; likeCount: number; commentCount: number
  liked: boolean; likeUsers: string[]; comments: any[]; createTime: string
  showCommentInput?: boolean; commentText?: string
}
const momentInput = ref('')
const momentList = ref<MomentItem[]>([])
let momentsLoaded = false

async function loadMoments() {
  try {
    const res: any = await getMomentList({ pageNum: 1, pageSize: 20 })
    const data = res.data || res.rows || []
    momentList.value = data.map((m: any) => ({
      ...m,
      images: m.images || [],
      likeUsers: m.likeUsers || [],
      comments: m.comments || [],
      showCommentInput: false,
      commentText: '',
    }))
    momentsLoaded = true
  } catch (e) {
    console.error('加载讨论圈失败', e)
  }
}

async function publishNewMoment() {
  if (!momentInput.value.trim()) return
  try {
    await publishMoment({ content: momentInput.value.trim() })
    momentInput.value = ''
    await loadMoments()
  } catch (e) {
    console.error('发布动态失败', e)
  }
}

async function doToggleLike(m: MomentItem) {
  try {
    const res: any = await toggleMomentLike(m.id)
    const liked = res.data
    m.liked = liked
    m.likeCount = liked ? m.likeCount + 1 : Math.max(0, m.likeCount - 1)
    // 刷新点赞列表
    if (liked && myProfile.value.name) {
      m.likeUsers = [...m.likeUsers, myProfile.value.name].slice(-5)
    } else {
      m.likeUsers = m.likeUsers.filter((n: string) => n !== myProfile.value.name)
    }
  } catch (e) {
    console.error('点赞失败', e)
  }
}

async function doComment(m: MomentItem) {
  if (!m.commentText?.trim()) return
  try {
    const res: any = await addMomentComment({ momentId: m.id, content: m.commentText!.trim() })
    const comment = res.data
    m.comments.push(comment)
    m.commentCount += 1
    m.commentText = ''
    m.showCommentInput = false
  } catch (e) {
    console.error('评论失败', e)
  }
}

const filteredConversations = computed(() => {
  let list = conversations.value
  if (activeTab.value === 'unread') {
    list = list.filter((c: Conv) => unreadSnapshot.value.includes(c.id))
  } else if (activeTab.value === 'group') {
    list = list.filter((c: Conv) => c.isGroup)
  }
  const q = searchText.value.trim()
  if (q) list = list.filter((c: Conv) => c.name.includes(q))
  // 先按置顶排序，再按最后消息时间倒序（最新的排最前面）
  return [...list].sort((a: Conv, b: Conv) => {
    if (a.pinned !== b.pinned) return b.pinned ? 1 : -1
    return new Date(b.lastTime || 0).getTime() - new Date(a.lastTime || 0).getTime()
  })
})

const messages = computed(() => currentConv.value ? (allMsgs.value[currentConv.value.id] || []) : [])

async function selectConv(c: Conv) {
  console.log('[IM] selectConv called, session:', c.id, c.name)
  currentConv.value = c
  c.unread = 0
  typingVisible.value = false
  // 每次切换都重新加载消息
  await loadMessages(c.id)
  console.log('[IM] messages loaded, count:', (allMsgs.value[c.id] || []).length)
  // 标记已读
  const msgs = allMsgs.value[c.id]
  if (msgs && msgs.length > 0) {
    const lastMsg = msgs[msgs.length - 1]
    if (lastMsg.id && typeof lastMsg.id === 'number') {
      markRead({ sessionId: c.id, messageId: lastMsg.id as number }).catch(() => {})
    }
  }
  nextTick(scrollEnd)
}

async function send() {
  if (!currentConv.value || !canSend.value) return
  const el = editorRef.value!
  const c = currentConv.value

  // 按 DOM 顺序遍历编辑器，按「文字段 / 图片」拆分为 parts
  const parts: Array<{type: 'text' | 'image'; value: string; file?: File}> = []

  function extractNodes(parent: Node) {
    parent.childNodes.forEach((node: Node) => {
      if (node.nodeType === Node.TEXT_NODE) {
        const t = node.textContent || ''
        if (t) {
          // 合并到前一个 text part
          if (parts.length > 0 && parts[parts.length - 1].type === 'text') {
            parts[parts.length - 1].value += t
          } else {
            parts.push({ type: 'text', value: t })
          }
        }
      } else if (node.nodeType === Node.ELEMENT_NODE) {
        const elem = node as HTMLElement
        if (elem.tagName === 'IMG' && elem.dataset.imgId) {
          const file = pendingImages.value.get(elem.dataset.imgId)
          if (file) parts.push({ type: 'image', value: '', file })
        } else if (elem.tagName === 'BR') {
          if (parts.length > 0 && parts[parts.length - 1].type === 'text') {
            parts[parts.length - 1].value += '\n'
          } else {
            parts.push({ type: 'text', value: '\n' })
          }
        } else if (elem.tagName === 'DIV' || elem.tagName === 'P') {
          // contenteditable 换行产生的 div/p，先加换行再递归
          if (parts.length > 0 && parts[parts.length - 1].type === 'text') {
            parts[parts.length - 1].value += '\n'
          } else {
            parts.push({ type: 'text', value: '\n' })
          }
          extractNodes(elem)
        } else {
          extractNodes(elem)
        }
      }
    })
  }
  extractNodes(el)

  // 清空编辑器
  el.innerHTML = ''
  pendingImages.value.clear()
  editorHasContent.value = false

  // 按顺序逐段发送：文字发 text，图片发 image
  for (const part of parts) {
    if (part.type === 'text') {
      const trimmed = part.value.trim()
      if (trimmed) {
        await sendTextContent(c, trimmed)
      }
    } else if (part.type === 'image' && part.file) {
      await uploadAndSendImage(part.file)
    }
  }
}

async function sendTextContent(c: Conv, content: string) {
  // 构造本地临时消息（含引用信息）
  const replyData = replyingMsg.value ? { sender: replyingMsg.value.sender, content: replyingMsg.value.content } : null
  const tempMsg: Msg = {
    id: `temp-${Date.now()}`,
    sender: myProfile.value.name,
    avatarColor: '#07c160',
    content,
    time: new Date().toISOString(),
    isSelf: true,
    isRead: false,
    replyTo: replyData || undefined,
  }
  if (!allMsgs.value[c.id]) allMsgs.value[c.id] = []
  allMsgs.value[c.id].push(tempMsg)
  c.lastMsg = content
  c.lastTime = tempMsg.time
  nextTick(scrollEnd)

  // 构建请求参数（含引用 + @列表）
  const payload: any = { sessionId: c.id, contentType: 'text', content }
  if (replyData) {
    payload.replyMsgId = replyingMsg.value?.id
    // 把引用信息编码到 extra 字段便于持久化（后端 replyMsg 字段可能不返回时的兜底）
    payload.extra = JSON.stringify({ replyTo: replyData })
  }
  if (pendingAtList.value.length > 0) {
    payload.atList = pendingAtList.value.map(a => ({ userId: a.userId, userName: a.userName, atType: a.atType }))
  }

  // 清除引用和@状态
  replyingMsg.value = null
  pendingAtList.value = []

  try {
    const res: any = await apiSendMessage(payload)
    if (res.data?.id) {
      tempMsg.id = res.data.id
      tempMsg.isRead = true
      // 发送成功后主动标记已读，防止后端计未读
      markRead({ sessionId: c.id, messageId: res.data.id }).catch(() => {})
    }
  } catch (e) {
    console.error('发送消息失败', e)
    tempMsg.content = content + ' [发送失败]'
  }
}

// ====== 图片上传 ======
const imageInputRef = ref<HTMLInputElement>()

function triggerImageUpload() {
  imageInputRef.value?.click()
}

/** 粘贴图片：push 到 pendingImages 并插入编辑器 */
function handlePaste(e: ClipboardEvent) {
  const clipData = e.clipboardData
  if (!clipData) return

  // 从 files 获取
  const files = clipData.files
  if (files && files.length > 0) {
    let hasImage = false
    for (const file of Array.from(files)) {
      if (file.type.startsWith('image/')) {
        hasImage = true
        insertImageToEditor(file)
      }
    }
    if (hasImage) {
      e.preventDefault()
      nextTick(() => onEditorInput())
      return
    }
  }

  // 从 items 获取（截图场景）
  const items = clipData.items
  if (items) {
    let hasImage = false
    for (const item of Array.from(items)) {
      if (item.kind === 'file' && item.type.startsWith('image/')) {
        const file = item.getAsFile()
        if (file) {
          hasImage = true
          insertImageToEditor(file)
        }
      }
    }
    if (hasImage) {
      e.preventDefault()
      nextTick(() => onEditorInput())
      return
    }
  }

  // 非图片粘贴：只保留纯文本
  e.preventDefault()
  const text = clipData.getData('text/plain') || ''
  if (text) document.execCommand('insertText', false, text)
  nextTick(() => onEditorInput())
}

/** 单调递增计数器 */
let imgIdSeq = 0

/** 在编辑器光标处插入内联图片缩略图（微信风格） */
function insertImageToEditor(file: File) {
  const editor = editorRef.value
  if (!editor) return

  const id = `img-${Date.now()}-${imgIdSeq++}`
  pendingImages.value.set(id, file)
  const url = URL.createObjectURL(file)
  const img = document.createElement('img')
  img.src = url
  img.dataset.imgId = id
  img.className = 'editor-inline-img'
  img.setAttribute('contenteditable', 'false')
  img.style.cssText = 'max-width:80px;max-height:80px;border-radius:6px;vertical-align:bottom;margin:2px 4px;object-fit:cover;border:1px solid #e5e6eb;cursor:default;'

  // 追加到编辑器末尾
  editor.appendChild(img)

  // 光标移到末尾
  const sel = window.getSelection()
  const range = document.createRange()
  range.selectNodeContents(editor)
  range.collapse(false)
  sel?.removeAllRanges()
  sel?.addRange(range)
}

/** 编辑器键盘事件：@弹窗键盘导航 + Enter 发送 */
function onEditorKeydown(e: KeyboardEvent) {
  // @弹窗打开时：上下选择 + Enter 确认
  if (showAtPopup.value) {
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      const max = filteredAtMembers.value.length - 1
      atHoverIdx.value = atHoverIdx.value >= max ? -1 : atHoverIdx.value + 1
      return
    }
    if (e.key === 'ArrowUp') {
      e.preventDefault()
      atHoverIdx.value = atHoverIdx.value <= -1 ? filteredAtMembers.value.length - 1 : atHoverIdx.value - 1
      return
    }
    if (e.key === 'Enter') {
      e.preventDefault()
      if (atHoverIdx.value === -1) {
        selectAtAll()
      } else {
        const user = filteredAtMembers.value[atHoverIdx.value]
        if (user) selectAtUser(user)
      }
      return
    }
    if (e.key === 'Escape') {
      e.preventDefault()
      showAtPopup.value = false
      atFilter.value = ''
      return
    }
  }
  // 正常 Enter 发送
  if (e.key === 'Enter' && !e.shiftKey && !e.ctrlKey && !e.altKey) {
    e.preventDefault()
    send()
  }
}

function onEditorInput() {
  const el = editorRef.value
  if (!el) return
  const text = el.innerText?.trim() || ''
  const imgs = el.querySelectorAll('img[data-img-id]')
  editorHasContent.value = text.length > 0 || imgs.length > 0
  // 发送 typing 状态
  if (editorHasContent.value) sendTypingStatus()
  // 同步检查哪些图片被用户删掉了（Backspace 删除）
  const currentIds = new Set(Array.from(imgs).map((img: Element) => (img as HTMLImageElement).dataset.imgId))
  for (const id of pendingImages.value.keys()) {
    if (!currentIds.has(id)) {
      pendingImages.value.delete(id)
    }
  }
  // @ 触发检测：光标前最后一个字符是 @
  if (currentConv.value?.isGroup) {
    const sel = window.getSelection()
    if (sel && sel.rangeCount > 0) {
      const range = sel.getRangeAt(0)
      const textNode = range.startContainer
      if (textNode.nodeType === Node.TEXT_NODE) {
        const before = (textNode.textContent || '').slice(0, range.startOffset)
        const atMatch = before.match(/@([^@\s]*)$/)
        if (atMatch) {
          atFilter.value = atMatch[1]
          if (!showAtPopup.value) {
            onAtTrigger()
          }
        } else {
          showAtPopup.value = false
          atFilter.value = ''
        }
      } else {
        // 光标不在文本节点中（如刚换行），检查是否刚输入了 @
        if (!showAtPopup.value) {
          // 不做 @ 检测
        }
      }
    }
  }
}

/** 上传图片并发送消息（复用逻辑） */
async function uploadAndSendImage(file: File) {
  if (!currentConv.value) return
  await uploadAndSendImageForConv(currentConv.value, file)
}

/** 上传图片并发送到指定会话 */
async function uploadAndSendImageForConv(c: Conv, file: File) {
  try {
    const res: any = await uploadFile(file)
    const minioUrl = res.data?.url
    if (!minioUrl) {
      console.error('[IM] 上传返回无URL', res)
      ElMessage.error('图片上传失败')
      return
    }
    const displayUrl = toDisplayUrl(minioUrl, 'image')
    const tempMsg: Msg = {
      id: `temp-img-${Date.now()}-${imgIdSeq++}`,
      sender: myProfile.value.name,
      avatarColor: '#07c160',
      content: displayUrl,
      contentType: 'image',
      time: new Date().toISOString(),
      isSelf: true,
      isRead: false,
    }
    if (!allMsgs.value[c.id]) allMsgs.value[c.id] = []
    allMsgs.value[c.id].push(tempMsg)
    c.lastMsg = '[图片]'
    c.lastTime = tempMsg.time
    nextTick(scrollEnd)

    const sendRes: any = await apiSendMessage({ sessionId: c.id, contentType: 'image', content: minioUrl })
    if (sendRes.data?.id) {
      tempMsg.id = sendRes.data.id
      tempMsg.isRead = true
    }
  } catch (e) {
    console.error('[IM] 图片上传失败', e)
    ElMessage.error('图片发送失败，请检查文件服务是否正常')
  }
}

async function handleImageSelected(e: Event) {
  const input = e.target as HTMLInputElement
  const files = input.files
  if (!files || files.length === 0 || !currentConv.value) return
  const c = currentConv.value
  // 必须先拷贝文件列表再清空 input，否则 input.value='' 会导致 files 被浏览器清空
  const fileList = Array.from(files)
  input.value = ''
  for (const file of fileList) {
    await uploadAndSendImageForConv(c, file)
  }
}

// ====== 图片预览 ======
const imageViewer = reactive({ visible: false, urlList: [] as string[], index: 0 })

function openImageViewer(url: string) {
  // 收集当前会话所有图片（含 image 类型和 mixed 中的图片）
  const allImages: string[] = []
  for (const m of messages.value) {
    if (m.contentType === 'image' && m.content) {
      allImages.push(m.content)
    } else if (m.contentType === 'mixed') {
      const parts = parseMixed(m.content)
      for (const p of parts) {
        if (p.type === 'image' && p.value) {
          allImages.push(toDisplayUrl(p.value, 'image'))
        }
      }
    }
  }
  const idx = allImages.indexOf(url)
  imageViewer.urlList = allImages.length > 0 ? allImages : [url]
  imageViewer.index = idx >= 0 ? idx : 0
  imageViewer.visible = true
}

function previewImage(url: string) {
  openImageViewer(url)
}

// ====== 右键菜单 ======
function openContextMenu(e: MouseEvent, conv: Conv) {
  ctxMenu.visible = true
  ctxMenu.x = e.clientX
  ctxMenu.y = e.clientY
  ctxMenu.conv = conv
}

function closeContextMenu() { ctxMenu.visible = false }

function closePopups() {
  ctxMenu.visible = false
  msgCtxMenu.visible = false
  profileCard.visible = false
  showEmojiPanel.value = false
}

// ====== 消息右键菜单 ======
const msgCtxMenu = reactive({ visible: false, x: 0, y: 0, msg: null as Msg | null })

function openMsgContextMenu(e: MouseEvent, msg: Msg) {
  msgCtxMenu.visible = true
  msgCtxMenu.x = e.clientX
  msgCtxMenu.y = e.clientY
  msgCtxMenu.msg = msg
  // 关闭其他弹窗
  ctxMenu.visible = false
  profileCard.visible = false
}

async function msgCtxAction(action: string) {
  const msg = msgCtxMenu.msg
  if (!msg) return
  switch (action) {
    case 'reply':
      replyToMsg(msg)
      break
    case 'copy':
      if (msg.contentType === 'image' || isImageContent(msg.content)) {
        // 图片消息：尝试复制图片到剪贴板
        copyImageToClipboard(msg.content)
      } else {
        navigator.clipboard.writeText(msg.content || '').then(() => {
          ElMessage.success('已复制')
        }).catch(() => {
          ElMessage.warning('复制失败')
        })
      }
      break
    case 'forward':
      forwardingMsg.value = msg
      showForwardDialog.value = true
      break
    case 'recall':
      // 2分钟内自己的消息可撤回，调用后端 API
      if (msg.isSelf) {
        const msgTime = new Date(msg.time).getTime()
        const now = Date.now()
        if (now - msgTime > 2 * 60 * 1000) {
          ElMessage.warning('超过2分钟，无法撤回')
        } else if (typeof msg.id === 'number') {
          try {
            await apiRecallMessage(msg.id)
            // 本地替换为撤回提示（后端会广播给其他人）
            if (currentConv.value) {
              const msgs = allMsgs.value[currentConv.value.id]
              if (msgs) {
                const idx = msgs.findIndex((m: Msg) => m.id === msg.id)
                if (idx >= 0) {
                  msgs.splice(idx, 1, {
                    id: msg.id,
                    sender: '',
                    avatarColor: '',
                    content: '你撤回了一条消息',
                    contentType: 'recall',
                    time: msg.time,
                    isSelf: false,
                    isRead: true,
                  } as any)
                }
              }
            }
          } catch (e: any) {
            ElMessage.warning(e?.msg || e?.message || '撤回失败')
          }
        } else {
          ElMessage.warning('消息还未发送完成，无法撤回')
        }
      }
      break
    case 'delete':
      // 本地删除
      if (currentConv.value) {
        const msgs = allMsgs.value[currentConv.value.id]
        if (msgs) {
          const idx = msgs.findIndex((m: Msg) => m.id === msg.id)
          if (idx >= 0) msgs.splice(idx, 1)
        }
      }
      break
  }
  msgCtxMenu.visible = false
}

function ctxAction(action: string) {
  const conv = ctxMenu.conv
  if (!conv) return
  switch (action) {
    case 'pin':
      conv.pinned = !conv.pinned
      saveConvSettings()
      break
    case 'mute':
      conv.muted = !conv.muted
      saveConvSettings()
      break
    case 'read': conv.unread = 0; break
    case 'hide':
      conversations.value = conversations.value.filter((c: Conv) => c.id !== conv.id)
      if (currentConv.value?.id === conv.id) currentConv.value = null
      break
    case 'delete':
      conversations.value = conversations.value.filter((c: Conv) => c.id !== conv.id)
      if (currentConv.value?.id === conv.id) currentConv.value = null
      break
  }
  ctxMenu.visible = false
}

/** 持久化会话设置（置顶、免打扰）到 localStorage */
function saveConvSettings() {
  const settings: Record<number, { pinned?: boolean; muted?: boolean }> = {}
  for (const c of conversations.value) {
    if (c.pinned || c.muted) {
      settings[c.id] = { pinned: c.pinned || undefined, muted: c.muted || undefined }
    }
  }
  localStorage.setItem('im_conv_settings', JSON.stringify(settings))
}

/** 从 localStorage 恢复会话设置 */
function restoreConvSettings() {
  try {
    const raw = localStorage.getItem('im_conv_settings')
    if (!raw) return
    const settings = JSON.parse(raw) as Record<number, { pinned?: boolean; muted?: boolean }>
    for (const c of conversations.value) {
      const s = settings[c.id]
      if (s) {
        c.pinned = !!s.pinned
        c.muted = !!s.muted
      }
    }
  } catch {}
}

// ====== 名片 ======
function getUserProfileById(userId: number): UserProfile {
  // 从通讯录按 userId 精确查找
  for (const dept of deptTree.value) {
    const user = dept.users.find((u: any) => u.userId === userId)
    if (user) {
      return {
        id: String(user.userId),
        name: user.nickName || user.userName || '',
        color: getColorById(user.userId),
        department: user.dept?.deptName || dept.label || '',
        position: user.post?.postName || '',
        jobTitle: user.dept?.deptName ? `${user.dept.deptName}` : '',
        phone: user.phonenumber || '-',
        email: user.email || '-',
        employeeId: String(user.userId),
      }
    }
  }
  // 当前用户自己
  if (userId === Number(userStore.id)) {
    return myProfile.value
  }
  return null as any
}

function getUserProfile(nameOrId: string | number): UserProfile {
  // 优先按 userId 数字查找
  if (typeof nameOrId === 'number' && nameOrId > 0) {
    const found = getUserProfileById(nameOrId)
    if (found) return found
  }
  const name = String(nameOrId)
  // 从已加载的通讯录数据中查找匹配用户（同时匹配 nickName 和 userName）
  for (const dept of deptTree.value) {
    const user = dept.users.find((u: any) => u.nickName === name || u.userName === name)
    if (user) {
      return {
        id: String(user.userId),
        name: user.nickName || user.userName || name,
        color: getColorById(user.userId),
        department: user.dept?.deptName || dept.label || '',
        position: user.post?.postName || '',
        jobTitle: user.dept?.deptName ? `${user.dept.deptName}` : '',
        phone: user.phonenumber || '-',
        email: user.email || '-',
        employeeId: String(user.userId),
      }
    }
  }
  // 如果是当前用户自己
  if (name === myProfile.value.name || name === userStore.name) {
    return myProfile.value
  }
  // 通讯录未加载或未匹配，返回基本信息
  return { id: 'unknown', name, color: '#86909c', department: '', position: '', jobTitle: '', phone: '-', email: '-', employeeId: '-' }
}

function showProfile(e: MouseEvent, user: UserProfile | string | number) {
  profileCard.x = e.clientX
  profileCard.y = e.clientY
  profileCard.visible = true

  // 支持传 userId(number)、name(string)、UserProfile(object)
  const lookupKey = typeof user === 'object' ? Number((user as UserProfile).id) || (user as UserProfile).name : user

  // 始终先尝试从通讯录获取完整信息
  if (!contactsLoaded) {
    const displayName = typeof lookupKey === 'number' ? '' : String(lookupKey)
    profileCard.user = { id: 'unknown', name: displayName, color: '#86909c', department: '', position: '', jobTitle: '', phone: '-', email: '-', employeeId: '-' }
    loadContacts().then(() => {
      profileCard.user = getUserProfile(lookupKey)
    })
  } else {
    profileCard.user = getUserProfile(lookupKey)
  }
}

// ====== 工具方法 ======

/** 将消息内容中的 @xxx 高亮为蓝色标签 */
function renderAtHighlight(content: string): string {
  if (!content) return ''
  // 转义 HTML，防止 XSS
  const escaped = content.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  // 匹配 @name（名字以空格或句末结束）
  return escaped.replace(/@([^\s@]+)/g, '<span class="at-highlight">@$1</span>')
}

/** 检查消息内容是否包含 @当前用户 或 @所有人 */
function hasAtMe(content: string): boolean {
  if (!content) return false
  const myName = myProfile.value.name
  const myUserName = userStore.name || ''
  return content.includes('@所有人') || content.includes(`@${myName}`) || (myUserName && content.includes(`@${myUserName}`))
}

/** 判断内容是否为图片（URL 或 [图片] 标记） */
function isImageContent(content: string): boolean {
  if (!content) return false
  if (content === '[图片]') return false
  return content.startsWith('http') && /\.(jpg|jpeg|png|gif|webp|bmp|svg)/i.test(content.split('?')[0])
    || content.includes('/file/download?fileUrl=')
}

/** 复制图片到剪贴板（通过 canvas 绕过跨域） */
async function copyImageToClipboard(url: string) {
  try {
    const img = new Image()
    img.crossOrigin = 'anonymous'
    img.src = url
    await new Promise<void>((resolve, reject) => {
      img.onload = () => resolve()
      img.onerror = () => reject(new Error('图片加载失败'))
    })
    const canvas = document.createElement('canvas')
    canvas.width = img.naturalWidth
    canvas.height = img.naturalHeight
    const ctx = canvas.getContext('2d')!
    ctx.drawImage(img, 0, 0)
    canvas.toBlob(async (blob) => {
      if (!blob) {
        ElMessage.warning('复制失败')
        return
      }
      try {
        await navigator.clipboard.write([
          new ClipboardItem({ 'image/png': blob })
        ])
        ElMessage.success('图片已复制')
      } catch {
        ElMessage.warning('浏览器不支持复制图片')
      }
    }, 'image/png')
  } catch {
    ElMessage.warning('图片复制失败，请右键图片另存')
  }
}

function scrollEnd() { if (chatBodyRef.value) chatBodyRef.value.scrollTop = chatBodyRef.value.scrollHeight }

function showTimeLine(idx: number) {
  if (idx === 0) return true
  const m = messages.value
  return new Date(m[idx].time).getTime() - new Date(m[idx-1].time).getTime() > 5 * 60000
}

function fmtTime(t: string) {
  const d = new Date(t), n = new Date()
  if (d.toDateString() === n.toDateString()) return pad(d.getHours()) + ':' + pad(d.getMinutes())
  const y = new Date(n); y.setDate(y.getDate()-1)
  if (d.toDateString() === y.toDateString()) return '昨天'
  return `${d.getMonth()+1}/${d.getDate()}`
}

function fmtMsgFull(t: string) {
  const d = new Date(t), n = new Date()
  const hm = pad(d.getHours()) + ':' + pad(d.getMinutes())
  if (d.toDateString() === n.toDateString()) return `今天 ${hm}`
  return `${d.getMonth()+1}月${d.getDate()}日 ${hm}`
}

function pad(n: number) { return String(n).padStart(2, '0') }
</script>

<style scoped>
* { box-sizing: border-box; margin: 0; padding: 0; }
.im-app {
  display: flex; width: 100vw; height: 100vh; overflow: hidden; overscroll-behavior: none;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
  font-size: 14px; color: #1d2129; background: #eef0f3; -webkit-font-smoothing: antialiased;
}

/* == Nav == */
.im-nav { width: 60px; background: linear-gradient(180deg,#2b2f38,#1f2229); display: flex; flex-direction: column; align-items: center; justify-content: space-between; padding: 14px 0 18px; flex-shrink: 0; user-select: none; }
.nav-top,.nav-bottom { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.nav-user { position: relative; margin-bottom: 20px; cursor: pointer; }
.user-avatar { background: #3370ff; color: #fff; font-size: 13px; font-weight: 500; }
.online-dot { position: absolute; bottom: 1px; right: 1px; width: 10px; height: 10px; border-radius: 50%; background: #00b42a; border: 2px solid #2b2f38; }
.nav-icon { width: 44px; height: 44px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; border-radius: 10px; color: rgba(255,255,255,0.55); cursor: pointer; transition: all .2s; }
.nav-icon:hover { color: #fff; background: rgba(255,255,255,0.08); }
.nav-icon.active { color: #fff; background: rgba(51,112,255,0.25); }
.nav-label { font-size: 10px; line-height: 1; }

/* == Sidebar == */
.im-sidebar { width: 300px; background: #fff; display: flex; flex-direction: column; flex-shrink: 0; border-right: 1px solid #eff0f1; }
.sidebar-top { padding: 18px 16px 0; }
.sidebar-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.sidebar-title { font-size: 18px; font-weight: 700; color: #1d2129; }
.sidebar-actions { display: flex; gap: 6px; }
.action-btn { width: 28px; height: 28px; display: flex; align-items: center; justify-content: center; border-radius: 6px; color: #4e5969; cursor: pointer; transition: all .15s; }
.action-btn:hover { background: #f2f3f5; color: #3370ff; }
.sidebar-search { margin-bottom: 12px; }
.search-input :deep(.el-input__wrapper) { border-radius: 8px; background: #f7f8fa; box-shadow: none !important; height: 34px; }
.search-input :deep(.el-input__inner) { font-size: 13px; }
.sidebar-tabs { display: flex; gap: 4px; margin-bottom: 8px; }
.tab-btn { padding: 5px 12px; font-size: 13px; border: none; border-radius: 16px; background: transparent; color: #4e5969; cursor: pointer; transition: all .15s; display: flex; align-items: center; gap: 4px; font-family: inherit; }
.tab-btn:hover { background: #f2f3f5; }
.tab-btn.active { background: #e8f3ff; color: #3370ff; font-weight: 500; }
.tab-count { font-size: 11px; min-width: 16px; height: 16px; line-height: 16px; text-align: center; border-radius: 8px; background: #f53f3f; color: #fff; padding: 0 4px; }

.sidebar-list { flex: 1; overflow-y: auto; padding: 0 6px; }
.sidebar-list::-webkit-scrollbar { width: 4px; }
.sidebar-list::-webkit-scrollbar-thumb { background: transparent; border-radius: 2px; }
.sidebar-list:hover::-webkit-scrollbar-thumb { background: #e0e0e0; }

.conv-item { display: flex; align-items: center; padding: 10px 10px; gap: 10px; border-radius: 10px; cursor: pointer; transition: background .12s; }
.conv-item:hover { background: #f7f8fa; }
.conv-item.active { background: #e8f3ff; }
.conv-item.pinned { background: #fafbfc; }
.conv-item.pinned.active { background: #e8f3ff; }
.conv-avatar-box { position: relative; flex-shrink: 0; }
.conv-avatar-box :deep(.el-avatar) { border-radius: 6px !important; }
.group-flag { position: absolute; bottom: -1px; right: -1px; width: 14px; height: 14px; border-radius: 50%; background: #3370ff; display: flex; align-items: center; justify-content: center; color: #fff; border: 1.5px solid #fff; }
.conv-detail { flex: 1; min-width: 0; }
.conv-row1 { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.conv-name { font-size: 14px; font-weight: 500; color: #1d2129; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 150px; display: flex; align-items: center; gap: 3px; }
.pin-icon { color: #3370ff; }
.conv-time { font-size: 11px; color: #a9aeb8; flex-shrink: 0; }
.conv-row2 { display: flex; align-items: center; justify-content: space-between; }
.conv-msg { font-size: 12px; color: #86909c; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; flex: 1; margin-right: 8px; display: flex; align-items: center; gap: 3px; }
.mute-icon { color: #c9cdd4; flex-shrink: 0; }
.conv-badge { min-width: 18px; height: 18px; line-height: 18px; padding: 0 5px; border-radius: 9px; background: #f53f3f; color: #fff; font-size: 10px; text-align: center; font-weight: 500; flex-shrink: 0; }
.conv-badge-muted { width: 8px; height: 8px; border-radius: 50%; background: #c9cdd4; flex-shrink: 0; }
.conv-at-tag { color: #f53f3f; font-size: 11px; font-weight: 500; flex-shrink: 0; margin-right: 2px; }

/* == Main chat == */
.im-main { flex: 1; display: flex; flex-direction: column; min-width: 0; background: #f7f8fa; position: relative; }
.im-main--empty { align-items: center; justify-content: center; }
.empty-box { text-align: center; }
.empty-title { font-size: 16px; font-weight: 500; color: #4e5969; margin-top: 16px; }
.empty-desc { font-size: 13px; color: #a9aeb8; margin-top: 6px; }

.main-header { height: 60px; padding: 0 24px; display: flex; align-items: center; justify-content: space-between; background: #fff; border-bottom: none; flex-shrink: 0; box-shadow: 0 1px 4px rgba(0,0,0,.03); position: relative; }
.header-info { display: flex; align-items: baseline; gap: 8px; }
.header-name { font-size: 15px; font-weight: 600; color: #1d2129; }
.header-name.clickable { cursor: pointer; transition: color 0.15s; }
.header-name.clickable:hover { color: #3370ff; }
.header-member { font-size: 12px; color: #86909c; cursor: pointer; transition: color 0.15s; padding: 2px 8px; border-radius: 10px; background: #f7f8fa; }
.header-member:hover { color: #3370ff; background: #e8f3ff; }
.header-status { font-size: 12px; }
.header-status.online { color: #00b42a; }
.header-status.online::before { content: ''; display: inline-block; width: 6px; height: 6px; border-radius: 50%; background: #00b42a; margin-right: 4px; vertical-align: middle; }
.header-ops { display: flex; gap: 4px; }
.op-btn { width: 32px; height: 32px; display: flex; align-items: center; justify-content: center; border-radius: 8px; color: #4e5969; cursor: pointer; transition: all .15s; }
.op-btn:hover { background: #f2f3f5; color: #3370ff; }

/* == Messages == */
.main-body { flex: 1; overflow-y: auto; padding: 16px 32px; overscroll-behavior: contain; }
.main-body::-webkit-scrollbar { width: 5px; }
.main-body::-webkit-scrollbar-thumb { background: transparent; border-radius: 3px; }
.main-body:hover::-webkit-scrollbar-thumb { background: #d9d9d9; }
.time-line { text-align: center; padding: 12px 0 8px; }
.time-line span { font-size: 11px; color: #a9aeb8; background: rgba(0,0,0,.03); padding: 3px 12px; border-radius: 12px; letter-spacing: 0.3px; }
.msg-item { display: flex; align-items: flex-start; gap: 8px; margin-bottom: 16px; padding: 4px 8px; border-radius: 10px; }
.msg-item.self { flex-direction: row-reverse; }
.msg-item.self .msg-box { align-items: flex-end; }
.msg-face { flex-shrink: 0; font-size: 12px; color: #fff; cursor: pointer; border-radius: 6px !important; }
.msg-face :deep(.el-avatar) { border-radius: 6px !important; }
.msg-box { display: flex; flex-direction: column; gap: 3px; max-width: 55%; position: relative; }
.msg-who { font-size: 12px; color: #86909c; padding-left: 4px; margin-bottom: 1px; }
.msg-text { padding: 10px 14px; font-size: 14px; line-height: 1.6; word-break: break-word; border-radius: 6px; cursor: default; position: relative; }
.text-other { background: #fff; color: #1d2129; border-top-left-radius: 2px; }
.text-mine { background: #95ec69; color: #000; border-top-right-radius: 2px; }
.msg-read-status { font-size: 11px; color: #a9aeb8; margin-top: 2px; }
.msg-image { max-width: 240px; max-height: 180px; border-radius: 6px; cursor: pointer; object-fit: contain; display: inline-block; }
.mixed-text { margin: 0 0 6px; }

/* == Footer == */
.main-footer { background: #fff; border-top: none; flex-shrink: 0; position: relative; box-shadow: 0 -1px 6px rgba(0,0,0,.03); }
.ft-toolbar { display: flex; align-items: center; gap: 4px; padding: 10px 20px 6px; }
.tool-btn { width: 30px; height: 30px; display: flex; align-items: center; justify-content: center; border-radius: 8px; color: #86909c; cursor: pointer; transition: all .15s; }
.tool-btn:hover { background: #f2f3f5; color: #3370ff; }
.ft-editor { padding: 6px 20px 0; position: relative; }
.editor-area { width: 100%; min-height: 72px; max-height: 150px; overflow-y: auto; border: none; outline: none; font-size: 14px; line-height: 1.6; font-family: inherit; color: #1d2129; background: transparent; cursor: text; word-break: break-word; white-space: pre-wrap; }
.editor-area:empty::before { content: ''; }
.editor-placeholder { position: absolute; top: 6px; left: 20px; color: #c9cdd4; font-size: 14px; pointer-events: none; }
.editor-inline-img { max-width: 80px; max-height: 80px; border-radius: 8px; vertical-align: bottom; margin: 2px 4px; object-fit: cover; border: 1px solid #e5e6eb; cursor: default; transition: box-shadow 0.15s; }
.editor-inline-img:hover { box-shadow: 0 2px 8px rgba(0,0,0,.1); }
.editor-area::placeholder { color: #c9cdd4; }
.ft-bottom { display: flex; align-items: center; justify-content: space-between; padding: 6px 20px 12px; }
.ft-hint { font-size: 11px; color: #c9cdd4; }
.btn-send { padding: 8px 28px; border: none; border-radius: 6px; background: #07c160; color: #fff; font-size: 14px; font-weight: 500; cursor: pointer; transition: all .2s; letter-spacing: 2px; font-family: inherit; }
.btn-send:hover { background: #06ad56; }
.btn-send:active { background: #059a4c; }
.btn-send.disabled { background: #a0d9b8; cursor: not-allowed; }

/* == 右键菜单 == */
.ctx-menu {
  position: fixed; z-index: 9999; background: #fff; border-radius: 8px; padding: 6px 0;
  box-shadow: 0 4px 16px rgba(0,0,0,.12); min-width: 160px; animation: ctxFadeIn .12s ease;
}
@keyframes ctxFadeIn { from { opacity: 0; transform: scale(.96); } to { opacity: 1; transform: scale(1); } }
.ctx-item { display: flex; align-items: center; gap: 8px; padding: 8px 16px; font-size: 13px; color: #1d2129; cursor: pointer; transition: background .1s; }
.ctx-item:hover { background: #f2f3f5; }
.ctx-item.ctx-danger { color: #f53f3f; }
.ctx-item.ctx-danger:hover { background: #fff1f0; }
.ctx-divider { height: 1px; background: #f2f3f5; margin: 4px 0; }

/* == 名片卡片 == */
.profile-card {
  position: fixed; z-index: 10000; width: 320px; background: #fff; border-radius: 12px; overflow: hidden;
  box-shadow: 0 8px 28px rgba(0,0,0,.15); animation: cardPop .15s ease;
}
@keyframes cardPop { from { opacity: 0; transform: scale(.95); } to { opacity: 1; transform: scale(1); } }

.profile-card-top {
  position: relative; padding: 24px 24px 20px; display: flex; align-items: center; gap: 14px; color: #fff;
}
.profile-card-base { flex: 1; }
.profile-name { font-size: 18px; font-weight: 600; margin-bottom: 4px; }
.profile-title { font-size: 12px; opacity: .85; }
.profile-close { position: absolute; top: 12px; right: 12px; background: none; border: none; color: rgba(255,255,255,.8); font-size: 16px; cursor: pointer; width: 24px; height: 24px; border-radius: 50%; display: flex; align-items: center; justify-content: center; transition: all .15s; }
.profile-close:hover { background: rgba(255,255,255,.2); color: #fff; }

.profile-card-body { padding: 20px 24px; }
.profile-row { display: flex; align-items: center; padding: 10px 0; border-bottom: 1px solid #f7f8fa; }
.profile-row:last-child { border-bottom: none; }
.profile-label { width: 56px; font-size: 13px; color: #86909c; flex-shrink: 0; }
.profile-value { font-size: 14px; color: #1d2129; }

.profile-card-footer { padding: 12px 24px 20px; text-align: center; }
.profile-btn { width: 100%; padding: 9px 0; border: none; border-radius: 8px; background: #3370ff; color: #fff; font-size: 14px; font-weight: 500; cursor: pointer; transition: all .15s; }
.profile-btn:hover { background: #2860e1; }

/* ======== 通讯录 ======== */
.dept-group { margin-bottom: 2px; }
.dept-header { display: flex; align-items: center; gap: 6px; padding: 10px 12px; cursor: pointer; border-radius: 6px; transition: background .12s; color: #4e5969; font-size: 13px; font-weight: 500; }
.dept-header:hover { background: #f7f8fa; }
.dept-header .el-icon { transition: transform .2s; transform: rotate(180deg); }
.dept-arrow-expanded { transform: rotate(0deg) !important; }
.dept-name-text { flex: 1; }
.dept-count { font-size: 11px; color: #a9aeb8; }
.dept-members { padding-left: 8px; }
.contact-item { display: flex; align-items: center; gap: 10px; padding: 8px 12px; border-radius: 8px; cursor: pointer; transition: background .12s; }
.contact-item:hover { background: #f2f3f5; }
.contact-info { flex: 1; min-width: 0; }
.contact-name { display: block; font-size: 14px; color: #1d2129; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.contact-dept { display: block; font-size: 12px; color: #86909c; margin-top: 2px; }

/* ======== 讨论圈 ======== */
.moment-main { flex: 1; display: flex; flex-direction: column; }
.moment-body { flex: 1; overflow-y: auto; padding: 20px 40px; max-width: 680px; margin: 0 auto; width: 100%; }
.moment-publish { display: flex; gap: 12px; padding: 20px; background: #fff; border-radius: 12px; margin-bottom: 16px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.moment-publish-box { flex: 1; }
.moment-textarea { width: 100%; border: 1px solid #e5e6eb; border-radius: 8px; padding: 10px 12px; font-size: 14px; line-height: 1.6; resize: none; font-family: inherit; outline: none; transition: border-color .2s; }
.moment-textarea:focus { border-color: #3370ff; }
.moment-publish-footer { display: flex; justify-content: flex-end; margin-top: 8px; }

.moment-card { background: #fff; border-radius: 12px; padding: 20px; margin-bottom: 12px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }
.moment-card-header { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.moment-card-user { flex: 1; }
.moment-user-name { display: block; font-size: 14px; font-weight: 600; color: #1d2129; }
.moment-user-dept { display: block; font-size: 12px; color: #86909c; margin-top: 2px; }
.moment-time { font-size: 11px; color: #a9aeb8; }
.moment-card-content { font-size: 14px; line-height: 1.7; color: #1d2129; margin-bottom: 12px; white-space: pre-wrap; word-break: break-word; }
.moment-card-images { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 12px; }
.moment-img { width: 120px; height: 120px; object-fit: cover; border-radius: 8px; cursor: pointer; }
.moment-card-actions { display: flex; gap: 20px; padding-top: 8px; border-top: 1px solid #f2f3f5; }
.moment-action { display: flex; align-items: center; gap: 4px; font-size: 13px; color: #86909c; cursor: pointer; transition: color .15s; }
.moment-action:hover { color: #3370ff; }
.moment-action.liked { color: #f53f3f; }
.moment-likes { display: flex; align-items: center; gap: 4px; padding: 8px 0 4px; font-size: 12px; color: #3370ff; }
.moment-comments { padding: 8px 0; }
.moment-comment-item { font-size: 13px; line-height: 1.8; color: #4e5969; }
.comment-author { font-weight: 500; color: #3370ff; }
.comment-reply { color: #86909c; }
.comment-text { color: #1d2129; }
.moment-comment-input { padding-top: 8px; }
.moment-empty { text-align: center; padding: 60px 0; font-size: 14px; color: #a9aeb8; }

/* ====== 引用回复条（飞书风格 - 输入框内部上方） ====== */
.reply-bar {
  display: flex;
  align-items: center;
  padding: 10px 20px;
  background: #f7f8fa;
  gap: 0;
  border-radius: 0;
}
.reply-bar-left {
  width: 3px;
  height: 24px;
  background: linear-gradient(180deg, #3370ff, #245bdb);
  border-radius: 2px;
  flex-shrink: 0;
  margin-right: 12px;
}
.reply-content {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}
.reply-label {
  font-weight: 600;
  color: #1d2129;
  margin-right: 8px;
}
.reply-text {
  color: #86909c;
}
.reply-close {
  cursor: pointer;
  color: #c9cdd4;
  font-size: 16px;
  margin-left: 12px;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: all 0.15s;
}
.reply-close:hover {
  color: #4e5969;
  background: #e5e6eb;
}

/* ====== 消息中的引用展示（气泡下方独立灰底条） ====== */
.msg-reply-ref {
  display: flex;
  align-items: stretch;
  background: #f4f5f7;
  border-radius: 4px;
  padding: 6px 10px;
  margin-top: 4px;
  font-size: 12px;
  cursor: pointer;
  max-width: 100%;
  overflow: hidden;
}
.msg-reply-ref:hover {
  background: #ecedf0;
}
.reply-ref-line {
  width: 2px;
  background: #07c160;
  border-radius: 1px;
  margin-right: 8px;
  flex-shrink: 0;
}
.reply-ref-body {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.reply-ref-sender {
  font-weight: 500;
  color: #1d2129;
  margin-right: 6px;
}
.reply-ref-text {
  color: #86909c;
}
.reply-ref-img {
  width: 32px;
  height: 32px;
  border-radius: 3px;
  object-fit: cover;
  vertical-align: middle;
}

/* ====== 消息操作纯右键，无 hover toolbar ====== */

/* 消息高亮闪烁（点击引用定位时） */
@keyframes msgFlash {
  0%, 100% { background: transparent; }
  50% { background: rgba(51, 112, 255, 0.06); }
}
.msg-item.highlight-flash {
  animation: msgFlash 0.5s ease 3;
  border-radius: 10px;
}

/* ====== @提及弹窗（飞书风格，紧贴输入框上方） ====== */
.at-popup {
  position: absolute;
  bottom: 100%;
  left: 12px;
  width: 280px;
  max-height: 320px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12), 0 0 0 1px rgba(0,0,0,.03);
  z-index: 100;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  margin-bottom: 8px;
}
.at-fade-enter-active,
.at-fade-leave-active {
  transition: opacity 0.15s ease, transform 0.15s ease;
}
.at-fade-enter-from,
.at-fade-leave-to {
  opacity: 0;
  transform: translateY(8px);
}
.at-popup-list {
  max-height: 260px;
  overflow-y: auto;
  padding: 4px 0;
}
.at-popup-list::-webkit-scrollbar { width: 4px; }
.at-popup-list::-webkit-scrollbar-thumb { background: #e5e6eb; border-radius: 2px; }

.at-popup-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 14px;
  cursor: pointer;
  transition: all 0.1s;
  border-left: 3px solid transparent;
}
.at-popup-item:hover,
.at-popup-item.hover {
  background: #f2f3f5;
  border-left-color: #3370ff;
}
.at-popup-all {
  border-bottom: 1px solid #f2f3f5;
  padding: 10px 14px;
}
.at-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 12px;
  font-weight: 500;
  flex-shrink: 0;
}
.at-avatar.all-avatar {
  background: #ff7d00;
  font-size: 13px;
  font-weight: 600;
}
.at-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.at-name {
  font-size: 13px;
  color: #1d2129;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.at-dept {
  font-size: 11px;
  color: #a9aeb8;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.at-popup-empty {
  padding: 20px;
  text-align: center;
  color: #c9cdd4;
  font-size: 12px;
}

/* ====== @高亮（v-html 动态内容需用 :deep） ====== */
.msg-text :deep(.at-highlight) {
  color: #3370ff;
  font-weight: 500;
  cursor: pointer;
  border-radius: 3px;
  padding: 0 2px;
}
.msg-text :deep(.at-highlight:hover) {
  background: rgba(51, 112, 255, 0.08);
}
.text-mine :deep(.at-highlight) {
  color: #1a6b2a;
  font-weight: 600;
}

/* ====== 撤回消息提示 ====== */
.msg-recall-tip {
  text-align: center;
  padding: 8px 0;
}
.msg-recall-tip span {
  font-size: 12px;
  color: #999;
  background: rgba(0,0,0,.03);
  padding: 3px 12px;
  border-radius: 4px;
}

/* ====== 转发弹窗 ====== */
.forward-mask {
  position: fixed;
  inset: 0;
  z-index: 2000;
  background: rgba(0, 0, 0, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
}
.forward-dialog {
  width: 360px;
  max-height: 500px;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 8px 32px rgba(0,0,0,.15);
  display: flex;
  flex-direction: column;
}
.forward-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #f2f3f5;
}
.forward-title {
  font-size: 16px;
  font-weight: 600;
  color: #1d2129;
}
.forward-close {
  cursor: pointer;
  color: #86909c;
  font-size: 16px;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  transition: all 0.15s;
}
.forward-close:hover {
  background: #f2f3f5;
  color: #1d2129;
}
.forward-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}
.forward-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.12s;
}
.forward-item:hover {
  background: #f2f3f5;
}
.forward-name {
  font-size: 14px;
  color: #1d2129;
  font-weight: 500;
}
.forward-empty {
  text-align: center;
  padding: 40px 0;
  font-size: 13px;
  color: #c9cdd4;
}

/* ====== Emoji 面板 ====== */
.emoji-panel {
  position: fixed;
  z-index: 2000;
  width: 340px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0,0,0,.12);
  padding: 12px;
}
.emoji-grid {
  display: grid;
  grid-template-columns: repeat(10, 1fr);
  gap: 2px;
  max-height: 260px;
  overflow-y: auto;
}
.emoji-grid::-webkit-scrollbar { width: 4px; }
.emoji-grid::-webkit-scrollbar-thumb { background: #e5e6eb; border-radius: 2px; }
.emoji-item {
  width: 30px;
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.1s;
}
.emoji-item:hover {
  background: #f2f3f5;
  transform: scale(1.2);
}

/* ====== 正在输入指示器 ====== */
.typing-indicator {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 24px;
  background: #fff;
  font-size: 12px;
  color: #86909c;
  border-bottom: 1px solid #f2f3f5;
}
.typing-dot {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: #86909c;
  animation: typingBounce 1.2s infinite;
}
.typing-dot:nth-child(2) { animation-delay: 0.2s; }
.typing-dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes typingBounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.4; }
  30% { transform: translateY(-3px); opacity: 1; }
}
.typing-text {
  margin-left: 4px;
}

/* ====== drawer-fade transition (转发弹窗) ====== */
.drawer-fade-enter-active,
.drawer-fade-leave-active {
  transition: opacity 0.2s ease;
}
.drawer-fade-enter-from,
.drawer-fade-leave-to {
  opacity: 0;
}
</style>
