<template>
  <div class="form-engine-upload" style="width: 100%;">
    <!-- 可编辑：显示上传控件 -->
    <el-upload
      v-if="!disabled"
      ref="uploadRef"
      v-model:file-list="fileList"
      :action="action"
      :headers="headers"
      :multiple="multiple"
      :accept="accept"
      :name="name"
      :list-type="listType"
      :auto-upload="autoUpload"
      :before-upload="handleBeforeUpload"
      :on-success="handleSuccess"
      :on-error="handleError"
      :on-remove="handleRemove"
    >
      <el-icon v-if="listType === 'picture-card'"><Plus /></el-icon>
      <el-button v-else type="primary" :icon="Upload">{{ buttonText }}</el-button>
      <template v-if="showTip" #tip>
        <div class="el-upload__tip">
          只能上传不超过 {{ fileSize }}{{ sizeUnit }} 的{{ accept }}文件
        </div>
      </template>
    </el-upload>

    <!-- 只读：仅展示文件 -->
    <div v-else class="form-engine-upload__readonly">
      <template v-if="fileList.length > 0">
        <!-- 图片卡片 -->
        <div v-if="listType === 'picture-card'" class="readonly-cards">
          <div v-for="(file, index) in fileList" :key="file.url + index" class="readonly-card">
            <img :src="file.url" />
          </div>
        </div>
        <!-- 文本列表 -->
        <ul v-else class="readonly-list">
          <li v-for="(file, index) in fileList" :key="file.url + index">
            <a :href="file.url" target="_blank">{{ getFileName(file.name) }}</a>
          </li>
        </ul>
      </template>
      <span v-else class="readonly-empty">无</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { Plus, Upload } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getToken } from '@/utils/auth'

interface UploadItem {
  name: string
  url: string
  uid?: string | number
  status?: string
  response?: any
}

const props = defineProps<{
  modelValue?: any
  action: string
  multiple?: boolean
  accept?: string
  name?: string
  listType?: string
  autoUpload?: boolean
  disabled?: boolean
  buttonText?: string
  fileSize?: number
  sizeUnit?: string
  showTip?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: Array<{ name: string; url: string }>): void
}>()

const uploadRef = ref()
const headers = ref({ Authorization: 'Bearer ' + getToken() })
const fileList = ref<UploadItem[]>([])

// modelValue（数组）转 fileList
function toFileList(val: any): UploadItem[] {
  if (!Array.isArray(val) || val.length === 0) {
    return []
  }
  return val.map((item: any, index: number) => {
    if (typeof item === 'string') {
      const fileName = item.split('/').pop() || `文件${index + 1}`
      return { name: fileName, url: item, status: 'success', uid: 'f-' + index + '-' + item }
    }
    return {
      name: item.name || `文件${index + 1}`,
      url: item.url,
      status: 'success',
      uid: item.uid || 'f-' + index + '-' + item.url
    }
  })
}

// fileList 转 modelValue（只取已成功上传、含 url 的文件）
function toModelValue(list: UploadItem[]): Array<{ name: string; url: string }> {
  return list
    .map(f => {
      // 上传成功后，url 在 response.data 中
      if (f.response && f.response.code === 200 && f.response.data) {
        return { name: f.response.data.name, url: f.response.data.url }
      }
      if (f.url) {
        return { name: f.name, url: f.url }
      }
      return null
    })
    .filter((f): f is { name: string; url: string } => f !== null)
}

// 比较两个文件列表的 url 集合是否一致
function sameUrls(a: UploadItem[], b: Array<{ name: string; url: string }>): boolean {
  if (a.length !== b.length) {
    return false
  }
  const ua = a.map(f => (f.response?.data?.url) || f.url).join(',')
  const ub = b.map(f => f.url).join(',')
  return ua === ub
}

// 外部 modelValue 变化（表单重置、审批详情异步加载）时重建 fileList
watch(
  () => props.modelValue,
  (val) => {
    const next = toFileList(val)
    // 内容相同则不重建，避免与内部上传形成循环
    const current = toModelValue(fileList.value)
    if (sameUrls(next, current)) {
      return
    }
    fileList.value = next
  },
  { deep: true, immediate: true }
)

function getFileName(name: string): string {
  if (!name) {
    return ''
  }
  return name.lastIndexOf('/') > -1 ? name.slice(name.lastIndexOf('/') + 1) : name
}

function handleBeforeUpload(file: File): boolean {
  const limit = props.fileSize || 2
  const unit = props.sizeUnit || 'MB'
  const maxBytes = unit === 'MB' ? limit * 1024 * 1024 : limit * 1024
  if (file.size > maxBytes) {
    ElMessage.error(`文件大小不能超过 ${limit}${unit}`)
    return false
  }
  return true
}

function handleSuccess(response: any): void {
  let res = response
  if (typeof res === 'string') {
    try {
      res = JSON.parse(res)
    } catch {
      res = null
    }
  }
  if (!res || res.code !== 200 || !res.data) {
    ElMessage.error((res && res.msg) || '上传失败')
    return
  }
  // el-upload 已通过 v-model:file-list 把文件加入 fileList，这里同步 modelValue
  emit('update:modelValue', toModelValue(fileList.value))
}

function handleError(): void {
  ElMessage.error('上传失败')
}

function handleRemove(): void {
  emit('update:modelValue', toModelValue(fileList.value))
}
</script>

<style scoped lang="scss">
.form-engine-upload__readonly {
  .readonly-cards {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;

    .readonly-card {
      width: 100px;
      height: 100px;
      border: 1px solid #dcdfe6;
      border-radius: 6px;
      overflow: hidden;

      img {
        width: 100%;
        height: 100%;
        object-fit: cover;
      }
    }
  }

  .readonly-list {
    list-style: none;
    padding: 0;
    margin: 0;

    li {
      line-height: 26px;

      a {
        color: #409eff;
        text-decoration: none;
      }
    }
  }

  .readonly-empty {
    color: #909399;
  }
}
</style>
