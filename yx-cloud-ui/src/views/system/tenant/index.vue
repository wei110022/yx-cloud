<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form" :class="{ 'is-expanded': searchExpanded }">
         <el-form-item prop="tenantName">
            <el-input
               v-model="queryParams.tenantName"
               placeholder="请输入租户名称"
               clearable
               style="width: 200px"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">租户名称</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="domain">
            <el-input
               v-model="queryParams.domain"
               placeholder="请输入绑定域名"
               clearable
               style="width: 200px"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">绑定域名</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="status" class="search-more">
            <el-select v-model="queryParams.status" placeholder="租户状态" clearable style="width: 200px">
               <template #prefix><span class="search-label">状态</span></template>
               <el-option
                  v-for="dict in sys_normal_disable"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item class="search-actions">
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button link type="primary" class="expand-btn" @click="searchExpanded = !searchExpanded">
               {{ searchExpanded ? '收起' : '展开' }}
               <el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon>
            </el-button>
         </el-form-item>
      </el-form>

      <div class="table-actions">
         <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['system:tenant:add']">新增</el-button>
         <el-button plain icon="Edit" :disabled="single" @click="handleUpdate" v-hasPermi="['system:tenant:edit']">修改</el-button>
         <el-dropdown trigger="click" :hide-on-click="false" class="table-actions-right">
            <el-button plain icon="Setting">列表设置</el-button>
            <template #dropdown>
               <el-dropdown-menu>
                  <el-dropdown-item>
                     <el-checkbox :indeterminate="colIndeterminate" v-model="colCheckAll" @change="toggleColCheckAll">列展示</el-checkbox>
                  </el-dropdown-item>
                  <div style="width:90%;height:1px;background:#ccc;margin:3px auto;"></div>
                  <el-dropdown-item v-for="(item, key) in columns" :key="key">
                     <el-checkbox v-model="item.visible" :label="item.label" />
                  </el-dropdown-item>
               </el-dropdown-menu>
            </template>
         </el-dropdown>
      </div>

      <el-table v-loading="loading" :data="tenantList" @selection-change="handleSelectionChange" height="500">
         <el-table-column type="selection" width="55" align="center" fixed="left" />
         <el-table-column label="租户名称" align="left" prop="tenantName" v-if="columns.tenantName.visible" min-width="160" :show-overflow-tooltip="true" fixed="left" />
         <el-table-column label="绑定域名" align="left" prop="domain" v-if="columns.domain.visible" min-width="180" :show-overflow-tooltip="true" />
         <el-table-column label="联系人" align="left" prop="contactName" v-if="columns.contactName.visible" width="120" :show-overflow-tooltip="true" />
         <el-table-column label="联系电话" align="left" prop="contactPhone" v-if="columns.contactPhone.visible" width="140" :show-overflow-tooltip="true" />
         <el-table-column label="状态" align="center" prop="status" v-if="columns.status.visible" width="100">
            <template #default="scope">
               <el-switch
                  v-model="scope.row.status"
                  active-value="0"
                  inactive-value="1"
                  @change="handleStatusChange(scope.row)"
                  v-hasPermi="['system:tenant:edit']"
               />
            </template>
         </el-table-column>
         <el-table-column label="到期时间" align="center" prop="expireTime" v-if="columns.expireTime.visible" width="180">
            <template #default="scope">
               <span>{{ scope.row.expireTime ? parseTime(scope.row.expireTime, '{y}-{m}-{d}') : '永不过期' }}</span>
            </template>
         </el-table-column>
         <el-table-column label="创建时间" align="center" prop="createTime" v-if="columns.createTime.visible" width="180">
            <template #default="scope">
               <span>{{ parseTime(scope.row.createTime) }}</span>
            </template>
         </el-table-column>
         <el-table-column label="操作" width="140" align="center" class-name="small-padding fixed-width" fixed="right">
            <template #default="scope">
               <el-button link type="primary" @click="handleUpdate(scope.row)" v-hasPermi="['system:tenant:edit']">修改</el-button>
            </template>
         </el-table-column>
      </el-table>

      <pagination
         v-show="total > 0"
         :total="total"
         v-model:page="queryParams.pageNum"
         v-model:limit="queryParams.pageSize"
         @pagination="getList"
      />

      <!-- 添加或修改租户对话框 -->
      <el-dialog :title="title" v-model="open" width="560px" append-to-body>
         <el-form ref="tenantRef" :model="form" :rules="rules" label-width="90px">
            <el-form-item label="租户名称" prop="tenantName">
               <el-input v-model="form.tenantName" placeholder="请输入租户名称" maxlength="64" />
            </el-form-item>
            <el-form-item label="绑定域名" prop="domain">
               <el-input v-model="form.domain" placeholder="请输入绑定域名，如 tenant-a.example.com" maxlength="128" />
            </el-form-item>
            <el-form-item label="联系人" prop="contactName">
               <el-input v-model="form.contactName" placeholder="请输入联系人姓名" maxlength="32" />
            </el-form-item>
            <el-form-item label="联系电话" prop="contactPhone">
               <el-input v-model="form.contactPhone" placeholder="请输入联系电话" maxlength="20" />
            </el-form-item>
            <el-form-item label="到期时间" prop="expireTime">
               <el-date-picker
                  v-model="form.expireTime"
                  type="date"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  placeholder="留空表示永不过期"
                  style="width: 100%"
               />
            </el-form-item>
            <el-form-item label="备注" prop="remark">
               <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" />
            </el-form-item>
         </el-form>
         <template #footer>
            <div class="dialog-footer">
               <el-button type="primary" @click="submitForm">确 定</el-button>
               <el-button @click="cancel">取 消</el-button>
            </div>
         </template>
      </el-dialog>

      <!-- 新建成功展示初始管理员账号 -->
      <el-dialog title="租户初始化成功" v-model="initOpen" width="420px" append-to-body>
         <el-alert type="success" :closable="false" show-icon title="租户已创建，请将以下初始账号提供给租户管理员，并提醒尽快修改密码。" />
         <el-descriptions :column="1" border style="margin-top: 16px">
            <el-descriptions-item label="初始账号">{{ initResult.account }}</el-descriptions-item>
            <el-descriptions-item label="初始密码">{{ initResult.password }}</el-descriptions-item>
         </el-descriptions>
         <template #footer>
            <div class="dialog-footer">
               <el-button type="primary" @click="initOpen = false">我已知晓</el-button>
            </div>
         </template>
      </el-dialog>
   </div>
</template>

<script setup lang="ts" name="Tenant">
import { listTenant, addTenant, getTenant, updateTenant, changeTenantStatus } from "@/api/system/tenant"
import type { SysTenant, TenantQueryParams, TenantInitResult } from '@/types'

const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict("sys_normal_disable")

const tenantList = ref<SysTenant[]>([])
const open = ref<boolean>(false)
const initOpen = ref<boolean>(false)
const initResult = ref<TenantInitResult>({})
const loading = ref<boolean>(true)
const searchExpanded = ref<boolean>(false)
const ids = ref<number[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")

const columns = reactive<Record<string, { label: string; visible: boolean }>>({
  tenantName: { label: '租户名称', visible: true },
  domain: { label: '绑定域名', visible: true },
  contactName: { label: '联系人', visible: true },
  contactPhone: { label: '联系电话', visible: true },
  status: { label: '状态', visible: true },
  expireTime: { label: '到期时间', visible: true },
  createTime: { label: '创建时间', visible: true },
})

const colCheckAll = computed({
  get() {
    return Object.values(columns).every(col => col.visible)
  },
  set(val: boolean) {
    Object.values(columns).forEach(col => col.visible = val)
  }
})

const colIndeterminate = computed(() => {
  const vals = Object.values(columns)
  const checkedCount = vals.filter(col => col.visible).length
  return checkedCount > 0 && checkedCount < vals.length
})

function toggleColCheckAll(val: boolean) {
  Object.values(columns).forEach(col => col.visible = val)
}

const data = reactive({
  form: {} as SysTenant,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    tenantName: undefined,
    domain: undefined,
    status: undefined
  } as TenantQueryParams,
  rules: {
    tenantName: [{ required: true, message: "租户名称不能为空", trigger: "blur" }],
    domain: [{ required: true, message: "绑定域名不能为空", trigger: "blur" }],
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询租户列表 */
function getList() {
  loading.value = true
  listTenant(queryParams.value).then(response => {
    tenantList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  form.value = {
    tenantId: undefined,
    tenantName: undefined,
    domain: undefined,
    contactName: undefined,
    contactPhone: undefined,
    expireTime: undefined,
    status: "0",
    remark: undefined
  }
  proxy.resetForm("tenantRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysTenant[]) {
  ids.value = selection.map(item => item.tenantId!)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加租户"
}

/** 修改按钮操作 */
function handleUpdate(row?: SysTenant) {
  reset()
  const tenantId = row?.tenantId || ids.value[0]
  getTenant(tenantId).then(response => {
    form.value = response.data!
    open.value = true
    title.value = "修改租户"
  })
}

/** 状态修改 */
function handleStatusChange(row: SysTenant) {
  const text = row.status === "0" ? "启用" : "禁用"
  proxy.$modal.confirm('确认要"' + text + '""' + row.tenantName + '"租户吗？').then(function() {
    return changeTenantStatus(row.tenantId!, row.status!)
  }).then(() => {
    proxy.$modal.msgSuccess(text + "成功")
  }).catch(() => {
    row.status = row.status === "0" ? "1" : "0"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["tenantRef"].validate((valid: boolean) => {
    if (valid) {
      if (form.value.tenantId != undefined) {
        updateTenant(form.value).then(() => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addTenant(form.value).then(response => {
          open.value = false
          getList()
          const result = (response.data || {}) as TenantInitResult
          if (result.account) {
            initResult.value = result
            initOpen.value = true
          } else {
            proxy.$modal.msgSuccess("新增成功")
          }
        })
      }
    }
  })
}

getList()
</script>
