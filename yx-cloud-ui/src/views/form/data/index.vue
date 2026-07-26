<template>
  <div class="app-container">
    <el-table
      v-loading="loading"
      :data="dataList"
      border
      height="500"
      @sort-change="handleSortChange"
      @row-click="handleRowClick"
      style="cursor: pointer;"
    >
      <!-- Fixed columns -->
      <el-table-column label="流程实例ID" prop="process_instance_id" min-width="180" :show-overflow-tooltip="true" sortable="custom" fixed="left" />
      <el-table-column label="流程状态" prop="status" width="100" align="center" sortable="custom">
        <template #default="{ row }">
          <el-tag
            :type="statusTagType(row.status)"
            size="small"
          >{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="当前处理人" prop="current_assignee" width="120" align="center" sortable="custom" :show-overflow-tooltip="true" />
      <el-table-column label="创建时间" prop="create_time" width="180" align="center" sortable="custom">
        <template #default="{ row }">
          <span>{{ parseTime(row.create_time) }}</span>
        </template>
      </el-table-column>

      <!-- Dynamic business columns -->
      <el-table-column
        v-for="col in bizColumns"
        :key="col.fieldId"
        :label="col.fieldName"
        :prop="col.columnName"
        min-width="140"
        :show-overflow-tooltip="true"
        sortable="custom"
      />
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- Detail dialog -->
    <el-dialog v-model="detailVisible" title="表单数据详情" width="700px" destroy-on-close>
      <FormRenderer
        v-if="detailSchema.length > 0"
        :schema="detailSchema"
        :form-conf="detailFormConf"
        :data="detailData"
        :detail-data="detailDetailData"
        :readonly="true"
      />
      <div v-else v-loading="detailLoading" style="min-height: 100px;" />
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="FormData">
import { useRoute } from 'vue-router'
import { getBizColumns, listBizData, getFormDataDetail } from '@/api/form/data'
import { getFormDefinition } from '@/api/form/definition'
import FormRenderer from '@/components/FormEngine/FormRenderer.vue'

const { proxy } = getCurrentInstance()
const route = useRoute()

const formDefinitionId = computed(() => String(route.params.formDefinitionId))

const loading = ref(true)
const dataList = ref<any[]>([])
const total = ref(0)
const bizColumns = ref<any[]>([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  formDefinitionId: '' as string,
  sortField: undefined as string | undefined,
  sortOrder: undefined as string | undefined,
})

// Detail dialog state
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailSchema = ref<any[]>([])
const detailFormConf = ref<any>({})
const detailData = ref<Record<string, any>>({})
const detailDetailData = ref<Record<string, any[]>>({})

/** Status helpers */
function statusTagType(status: string) {
  const map: Record<string, string> = {
    '草稿': 'info',
    '审批中': 'warning',
    '已完成': 'success',
    '已驳回': 'danger',
    completed: 'success',
  }
  return map[status] || 'info'
}

function statusLabel(status: string) {
  return status || '-'
}

/** Load column definitions */
async function loadColumns() {
  try {
    const res: any = await getBizColumns(formDefinitionId.value)
    // Only show main table columns (detailKey is null)
    bizColumns.value = (res.data || []).filter((c: any) => !c.detailKey)
  } catch {
    bizColumns.value = []
  }
}

/** Load data list */
function getList() {
  loading.value = true
  queryParams.formDefinitionId = formDefinitionId.value
  listBizData(queryParams).then((response: any) => {
    dataList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** Handle sort change */
function handleSortChange({ prop, order }: any) {
  if (order) {
    queryParams.sortField = prop
    queryParams.sortOrder = order === 'ascending' ? 'asc' : 'desc'
  } else {
    queryParams.sortField = undefined
    queryParams.sortOrder = undefined
  }
  queryParams.pageNum = 1
  getList()
}

/** Handle row click → show detail dialog */
async function handleRowClick(row: any) {
  detailVisible.value = true
  detailLoading.value = true
  detailSchema.value = []
  detailFormConf.value = {}
  detailData.value = {}
  detailDetailData.value = {}

  try {
    // Load form definition to get schema
    const defRes: any = await getFormDefinition(formDefinitionId.value)
    const formDef = defRes.data
    if (formDef && formDef.formJson) {
      const parsed = JSON.parse(formDef.formJson)
      detailSchema.value = parsed.drawingList || []
      detailFormConf.value = parsed.formConf || {}
    }

    // Load form data detail
    const processInstanceId = row.process_instance_id
    if (processInstanceId) {
      const dataRes: any = await getFormDataDetail(processInstanceId)
      if (dataRes.data) {
        detailData.value = dataRes.data.formData || {}
        detailDetailData.value = dataRes.data.detailData || {}
      }
    }
  } catch (e) {
    console.error('Failed to load form data detail', e)
  } finally {
    detailLoading.value = false
  }
}

// Initialize on mount
onMounted(async () => {
  await loadColumns()
  getList()
})
</script>

<style scoped lang="scss">
.app-container {
  padding: 20px;
}
</style>
