<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form" :class="{ 'is-expanded': searchExpanded }">
      <el-form-item prop="tableName">
        <el-input
          v-model="queryParams.tableName"
          placeholder="请输入表名称"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        >
          <template #prefix><span class="search-label">表名称</span></template>
        </el-input>
      </el-form-item>
      <el-form-item prop="tableComment">
        <el-input
          v-model="queryParams.tableComment"
          placeholder="请输入表描述"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        >
          <template #prefix><span class="search-label">表描述</span></template>
        </el-input>
      </el-form-item>
      <el-form-item style="width: 308px" class="search-more">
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
      <el-button type="primary" plain icon="Download" :disabled="multiple" @click="handleGenTable" v-hasPermi="['tool:gen:code']">生成</el-button>
      <el-button plain icon="Upload" @click="openImportTable" v-hasPermi="['tool:gen:import']">导入</el-button>
      <el-button plain icon="Edit" :disabled="single" @click="handleEditTable" v-hasPermi="['tool:gen:edit']">修改</el-button>
      <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['tool:gen:remove']">删除</el-button>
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

    <el-table ref="genRef" v-loading="loading" :data="tableList" @selection-change="handleSelectionChange" :default-sort="defaultSort" @sort-change="handleSortChange" height="500">
      <el-table-column type="selection" align="center" width="55" fixed="left"></el-table-column>
      <el-table-column label="表名称" align="left" prop="tableName" v-if="columns.tableName.visible" width="200" :show-overflow-tooltip="true" fixed="left" />
      <el-table-column label="表描述" align="left" prop="tableComment" v-if="columns.tableComment.visible" width="200" :show-overflow-tooltip="true" />
      <el-table-column label="实体" align="left" prop="className" v-if="columns.className.visible" min-width="200" :show-overflow-tooltip="true" />
      <el-table-column label="创建时间" align="center" prop="createTime" v-if="columns.createTime.visible" width="180" sortable="custom" :sort-orders="['descending', 'ascending']" />
      <el-table-column label="更新时间" align="center" prop="updateTime" v-if="columns.updateTime.visible" width="180" sortable="custom" :sort-orders="['descending', 'ascending']" />
      <el-table-column label="操作" align="center" width="300" class-name="small-padding fixed-width" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handlePreview(scope.row)" v-hasPermi="['tool:gen:preview']">预览</el-button>
          <el-button link type="primary" @click="handleEditTable(scope.row)" v-hasPermi="['tool:gen:edit']">编辑</el-button>
          <el-button link type="primary" @click="handleDelete(scope.row)" v-hasPermi="['tool:gen:remove']">删除</el-button>
          <el-button link type="primary" @click="handleSynchDb(scope.row)" v-hasPermi="['tool:gen:edit']">同步</el-button>
          <el-button link type="primary" @click="handleGenTable(scope.row)" v-hasPermi="['tool:gen:code']">生成代码</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
    <!-- 预览界面 -->
    <el-dialog :title="preview.title" v-model="preview.open" width="80%" top="5vh" append-to-body class="scrollbar">
      <el-tabs v-model="preview.activeName">
        <el-tab-pane
          v-for="(value, key) in preview.data"
          :label="String(key).substring(String(key).lastIndexOf('/')+1,String(key).indexOf('.vm'))"
          :name="String(key).substring(String(key).lastIndexOf('/')+1,String(key).indexOf('.vm'))"
          :key="value"
        >
          <el-link underline="never" icon="DocumentCopy" v-copyText="value" v-copyText:callback="copyTextSuccess" style="float:right">&nbsp;复制</el-link>
          <pre>{{ value }}</pre>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
    <import-table ref="importRef" @ok="handleQuery" />
  </div>
</template>

<script setup lang="ts" name="Gen">
import { listTable, previewTable, delTable, genCode, synchDb } from "@/api/tool/gen"
import importTable from "./importTable.vue"
import type { GenTable, GenQueryParams } from '@/types/api/tool/gen'

const route = useRoute()
const { proxy } = getCurrentInstance()

const tableList = ref<GenTable[]>([])
const loading = ref<boolean>(true)
const searchExpanded = ref<boolean>(false)
const ids = ref<number[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const tableNames = ref<string[]>([])
const dateRange = ref<string[]>([])
const uniqueId = ref<string>("")
const defaultSort = ref({ prop: "createTime", order: "descending" })

const columns = reactive<Record<string, { label: string; visible: boolean }>>({
  tableName: { label: '表名称', visible: true },
  tableComment: { label: '表描述', visible: true },
  className: { label: '实体', visible: true },
  createTime: { label: '创建时间', visible: true },
  updateTime: { label: '更新时间', visible: true },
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
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    tableName: undefined,
    tableComment: undefined,
    orderByColumn: defaultSort.value.prop,
    isAsc: defaultSort.value.order
  } as GenQueryParams,
  preview: {
    open: false,
    title: "代码预览",
    data: {},
    activeName: "domain.java"
  }
})

const { queryParams, preview } = toRefs(data)

onActivated(() => {
  const time = route.query.t
  if (time != null && time != uniqueId.value) {
    uniqueId.value = time
    queryParams.value.pageNum = Number(route.query.pageNum)
    dateRange.value = []
    proxy.resetForm("queryForm")
    getList()
  }
})

/** 查询表集合 */
function getList() {
  loading.value = true
  listTable(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
    tableList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 生成代码操作 */
function handleGenTable(row: GenTable) {
  const tbNames = row.tableName || tableNames.value
  if (tbNames == "") {
    proxy.$modal.msgError("请选择要生成的数据")
    return
  }
  if (row.genType === "1") {
    genCode(row.tableName!).then(() => {
      proxy.$modal.msgSuccess("成功生成到自定义路径：" + row.genPath)
    })
  } else {
    const zipName = Array.isArray(tbNames) ? "yx.zip" : tbNames + ".zip"
    proxy.$download.zip("/code/gen/batchGenCode?tables=" + tbNames, zipName)
  }
}

/** 同步数据库操作 */
function handleSynchDb(row: GenTable) {
  const tableName = row.tableName
  proxy.$modal.confirm('确认要强制同步"' + tableName + '"表结构吗？').then(function () {
    return synchDb(tableName!)
  }).then(() => {
    proxy.$modal.msgSuccess("同步成功")
  }).catch(() => {})
}

/** 打开导入表弹窗 */
function openImportTable() {
  proxy.$refs["importRef"].show()
}

/** 重置按钮操作 */
function resetQuery() {
  dateRange.value = []
  proxy.resetForm("queryRef")
  queryParams.value.pageNum = 1
  proxy.$refs["genRef"].sort(defaultSort.value.prop, defaultSort.value.order)
}

/** 预览按钮 */
function handlePreview(row: GenTable) {
  previewTable(row.tableId!).then(response => {
    preview.value.data = response.data
    preview.value.open = true
    preview.value.activeName = "domain.java"
  })
}

/** 复制代码成功 */
function copyTextSuccess() {
  proxy.$modal.msgSuccess("复制成功")
}

// 多选框选中数据
function handleSelectionChange(selection: GenTable[]) {
  ids.value = selection.map(item => item.tableId)
  tableNames.value = selection.map(item => item.tableName)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 排序触发事件 */
function handleSortChange(column: any) {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 修改按钮操作 */
function handleEditTable(row?: GenTable) {
  const tableId = row?.tableId || ids.value[0]
  const tableName = row?.tableName || tableNames.value[0]
  const params = { pageNum: queryParams.value.pageNum }
  proxy.$tab.openPage("修改[" + tableName + "]生成配置", '/tool/gen-edit/index/' + tableId, params)
}

/** 删除按钮操作 */
function handleDelete(row?: GenTable) {
  const tableIds = row?.tableId || ids.value
  proxy.$modal.confirm('是否确认删除表编号为"' + tableIds + '"的数据项？').then(function () {
    return delTable(tableIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

getList()
</script>
