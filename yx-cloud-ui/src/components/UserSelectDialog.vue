<template>
  <el-dialog :title="multiple ? '选择用户（多选）' : '选择用户'" v-model="visible"
             width="600px" append-to-body destroy-on-close>
    <el-input v-model="keyword" placeholder="搜索用户名/昵称" clearable size="small"
              style="margin-bottom: 12px;" @input="onSearch" />
    <el-table ref="tableRef" :data="userList" v-loading="loading" size="small" border
              max-height="300" @selection-change="onSelectionChange" @row-click="onRowClick"
              highlight-current-row>
      <el-table-column v-if="multiple" type="selection" width="45" />
      <el-table-column v-else label="" width="45">
        <template #default="{ row }">
          <el-radio v-model="singleSelected" :label="row.userId">&nbsp;</el-radio>
        </template>
      </el-table-column>
      <el-table-column label="用户名" prop="userName" min-width="100" />
      <el-table-column label="昵称" prop="nickName" min-width="100" />
      <el-table-column label="部门" prop="dept.deptName" min-width="100" />
    </el-table>
    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
                v-model:limit="queryParams.pageSize" @pagination="loadUsers" layout="total, prev, pager, next" />
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="handleConfirm" :disabled="selectedUsers.length === 0">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { listUser } from '@/api/system/user'

interface Props {
  multiple?: boolean
}

const props = withDefaults(defineProps<Props>(), { multiple: false })
const emit = defineEmits<{
  (e: 'confirm', users: any[]): void
}>()

const visible = defineModel<boolean>({ default: false })

const keyword = ref('')
const loading = ref(false)
const userList = ref<any[]>([])
const total = ref(0)
const queryParams = ref({ pageNum: 1, pageSize: 10, userName: '' })
const selectedUsers = ref<any[]>([])
const singleSelected = ref<number | null>(null)
const tableRef = ref<any>(null)

let searchTimer: ReturnType<typeof setTimeout> | null = null

function onSearch() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    queryParams.value.pageNum = 1
    queryParams.value.userName = keyword.value
    loadUsers()
  }, 300)
}

async function loadUsers() {
  loading.value = true
  try {
    const res = await listUser(queryParams.value as any)
    userList.value = res.rows || []
    total.value = res.total || 0
  } catch { userList.value = [] }
  finally { loading.value = false }
}

function onSelectionChange(rows: any[]) {
  if (props.multiple) selectedUsers.value = rows
}

function onRowClick(row: any) {
  if (!props.multiple) {
    singleSelected.value = row.userId
    selectedUsers.value = [row]
  }
}

function handleConfirm() {
  emit('confirm', selectedUsers.value)
  visible.value = false
}

watch(visible, (val) => {
  if (val) {
    keyword.value = ''
    selectedUsers.value = []
    singleSelected.value = null
    queryParams.value = { pageNum: 1, pageSize: 10, userName: '' }
    loadUsers()
  }
})
</script>
