<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form" :class="{ 'is-expanded': searchExpanded }">
         <el-form-item prop="configName">
            <el-input
               v-model="queryParams.configName"
               placeholder="请输入参数名称"
               clearable
               style="width: 240px"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">参数名称</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="configKey">
            <el-input
               v-model="queryParams.configKey"
               placeholder="请输入参数键名"
               clearable
               style="width: 240px"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">参数键名</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="configType" class="search-more">
            <el-select v-model="queryParams.configType" placeholder="系统内置" clearable style="width: 240px">
               <template #prefix><span class="search-label">系统内置</span></template>
               <el-option
                  v-for="dict in sys_yes_no"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item style="width: 308px;" class="search-more">
            <el-date-picker
               v-model="dateRange"
               value-format="YYYY-MM-DD"
               type="daterange"
               range-separator="-"
               start-placeholder="开始日期"
               end-placeholder="结束日期"
            >
               <template #prefix><span class="search-label">创建时间</span></template>
            </el-date-picker>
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
         <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['system:config:add']">新增</el-button>
         <el-button plain icon="Edit" :disabled="single" @click="handleUpdate" v-hasPermi="['system:config:edit']">修改</el-button>
         <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:config:remove']">删除</el-button>
         <el-button plain icon="Download" @click="handleExport" v-hasPermi="['system:config:export']">导出</el-button>
         <el-button plain icon="Refresh" @click="handleRefreshCache" v-hasPermi="['system:config:remove']">刷新缓存</el-button>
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

      <el-table v-loading="loading" :data="configList" @selection-change="handleSelectionChange" height="500">
         <el-table-column type="selection" width="55" align="center" fixed="left" />
         <el-table-column label="参数主键" align="right" prop="configId" v-if="columns.configId.visible" width="100" :show-overflow-tooltip="true" />
         <el-table-column label="参数名称" align="left" prop="configName" v-if="columns.configName.visible" width="200" :show-overflow-tooltip="true" fixed="left" />
         <el-table-column label="参数键名" align="left" prop="configKey" v-if="columns.configKey.visible" width="200" :show-overflow-tooltip="true" />
         <el-table-column label="参数键值" align="left" prop="configValue" v-if="columns.configValue.visible" width="200" :show-overflow-tooltip="true" />
         <el-table-column label="系统内置" align="center" prop="configType" v-if="columns.configType.visible" width="100">
            <template #default="scope">
               <dict-tag :options="sys_yes_no" :value="scope.row.configType" />
            </template>
         </el-table-column>
         <el-table-column label="备注" align="left" prop="remark" v-if="columns.remark.visible" min-width="200" :show-overflow-tooltip="true" />
         <el-table-column label="创建时间" align="center" prop="createTime" v-if="columns.createTime.visible" width="180">
            <template #default="scope">
               <span>{{ parseTime(scope.row.createTime) }}</span>
            </template>
         </el-table-column>
         <el-table-column label="操作" align="center" width="180" class-name="small-padding fixed-width" fixed="right">
            <template #default="scope">
               <el-button link type="primary" @click="handleUpdate(scope.row)" v-hasPermi="['system:config:edit']">修改</el-button>
               <el-button link type="primary" @click="handleDelete(scope.row)" v-hasPermi="['system:config:remove']">删除</el-button>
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

      <!-- 添加或修改参数配置对话框 -->
      <el-dialog :title="title" v-model="open" width="500px" append-to-body>
         <el-form ref="configRef" :model="form" :rules="rules" label-width="80px">
            <el-form-item label="参数名称" prop="configName">
               <el-input v-model="form.configName" placeholder="请输入参数名称" />
            </el-form-item>
            <el-form-item label="参数键名" prop="configKey">
               <el-input v-model="form.configKey" placeholder="请输入参数键名" />
            </el-form-item>
            <el-form-item label="参数键值" prop="configValue">
               <el-input v-model="form.configValue" type="textarea" placeholder="请输入参数键值" />
            </el-form-item>
            <el-form-item label="系统内置" prop="configType">
               <el-radio-group v-model="form.configType">
                  <el-radio
                     v-for="dict in sys_yes_no"
                     :key="dict.value"
                     :value="dict.value"
                  >{{ dict.label }}</el-radio>
               </el-radio-group>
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
   </div>
</template>

<script setup lang="ts" name="Config">
import type { SysConfig, ConfigQueryParams } from '@/types/api/system/config'
import { listConfig, getConfig, delConfig, addConfig, updateConfig, refreshCache } from "@/api/system/config"

const { proxy } = getCurrentInstance()
const { sys_yes_no } = proxy.useDict("sys_yes_no")

const configList = ref<SysConfig[]>([])
const open = ref<boolean>(false)
const loading = ref<boolean>(true)
const searchExpanded = ref<boolean>(false)
const ids = ref<number[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")
const dateRange = ref<string[]>([])

const columns = reactive<Record<string, { label: string; visible: boolean }>>({
  configId: { label: '参数主键', visible: true },
  configName: { label: '参数名称', visible: true },
  configKey: { label: '参数键名', visible: true },
  configValue: { label: '参数键值', visible: true },
  configType: { label: '系统内置', visible: true },
  remark: { label: '备注', visible: true },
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
  form: {} as SysConfig,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    configName: undefined,
    configKey: undefined,
    configType: undefined
  } as ConfigQueryParams,
  rules: {
    configName: [{ required: true, message: "参数名称不能为空", trigger: "blur" }],
    configKey: [{ required: true, message: "参数键名不能为空", trigger: "blur" }],
    configValue: [{ required: true, message: "参数键值不能为空", trigger: "blur" }]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询参数列表 */
function getList() {
  loading.value = true
  listConfig(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
    configList.value = response.rows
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
    configId: undefined,
    configName: undefined,
    configKey: undefined,
    configValue: undefined,
    configType: "Y",
    remark: undefined
  }
  proxy.resetForm("configRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  dateRange.value = []
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysConfig[]) {
  ids.value = selection.map(item => item.configId!)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加参数"
}

/** 修改按钮操作 */
function handleUpdate(row: SysConfig) {
  reset()
  const configId = row.configId || ids.value[0]
  getConfig(configId).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改参数"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["configRef"].validate((valid: boolean) => {
    if (valid) {
      if (form.value.configId != undefined) {
        updateConfig(form.value).then(() => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addConfig(form.value).then(() => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row: SysConfig) {
  const configIds = row.configId || ids.value
  proxy.$modal.confirm('是否确认删除参数编号为"' + configIds + '"的数据项？').then(function () {
    return delConfig(configIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download("system/config/export", {
    ...queryParams.value
  }, `config_${new Date().getTime()}.xlsx`)
}

/** 刷新缓存按钮操作 */
function handleRefreshCache() {
  refreshCache().then(() => {
    proxy.$modal.msgSuccess("刷新缓存成功")
  })
}

getList()
</script>
