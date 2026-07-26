<template>
  <el-dialog v-model="visible" title="表结构预览" width="900px" destroy-on-close>
    <!-- JSON 引擎提示 -->
    <el-alert
      v-if="preview && preview.engineType === 'json'"
      title="当前使用 JSON 引擎，不会创建物理表"
      type="info"
      show-icon
      :closable="false"
      style="margin-bottom: 16px;"
    />

    <div v-if="loading" style="text-align: center; padding: 40px 0;">
      <el-icon class="is-loading"><Loading /></el-icon> 加载中...
    </div>

    <template v-else-if="preview">
      <!-- 主表 -->
      <div v-if="preview.mainTable" style="margin-bottom: 24px;">
        <h4 style="margin: 0 0 8px 0;">主表：{{ preview.mainTable.tableName }}</h4>

        <div style="margin-bottom: 12px;">
          <span style="font-weight: 500; color: #606266;">固定字段</span>
          <el-table :data="preview.mainTable.fixedColumns" border size="small" style="margin-top: 4px;">
            <el-table-column prop="columnName" label="列名" />
            <el-table-column prop="columnType" label="列类型" />
            <el-table-column prop="comment" label="注释" />
          </el-table>
        </div>

        <div>
          <span style="font-weight: 500; color: #606266;">业务字段</span>
          <el-table :data="preview.mainTable.bizColumns" border size="small" style="margin-top: 4px;">
            <el-table-column prop="columnName" label="列名" />
            <el-table-column prop="columnType" label="列类型" />
            <el-table-column prop="comment" label="注释" />
          </el-table>
          <div v-if="!preview.mainTable.bizColumns?.length" style="color: #999; font-size: 13px; padding: 8px 0;">
            暂无业务字段
          </div>
        </div>
      </div>

      <!-- 明细表 -->
      <div v-for="detail in preview.detailTables" :key="detail.detailKey" style="margin-bottom: 24px;">
        <h4 style="margin: 0 0 8px 0;">明细表：{{ detail.tableName }}</h4>

        <div style="margin-bottom: 12px;">
          <span style="font-weight: 500; color: #606266;">固定字段</span>
          <el-table :data="detail.fixedColumns" border size="small" style="margin-top: 4px;">
            <el-table-column prop="columnName" label="列名" />
            <el-table-column prop="columnType" label="列类型" />
            <el-table-column prop="comment" label="注释" />
          </el-table>
        </div>

        <div>
          <span style="font-weight: 500; color: #606266;">业务字段</span>
          <el-table :data="detail.bizColumns" border size="small" style="margin-top: 4px;">
            <el-table-column prop="columnName" label="列名" />
            <el-table-column prop="columnType" label="列类型" />
            <el-table-column prop="comment" label="注释" />
          </el-table>
          <div v-if="!detail.bizColumns?.length" style="color: #999; font-size: 13px; padding: 8px 0;">
            暂无业务字段
          </div>
        </div>
      </div>
    </template>

    <div v-else style="text-align: center; color: #999; padding: 40px 0;">
      暂无预览数据
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import { previewFormTable } from '@/api/form/definition'

interface ColumnPreview {
  columnName: string
  columnType: string
  comment: string
}

interface TablePreviewVO {
  engineType: string
  mainTable: {
    tableName: string
    fixedColumns: ColumnPreview[]
    bizColumns: ColumnPreview[]
  }
  detailTables: Array<{
    detailKey: string
    tableName: string
    fixedColumns: ColumnPreview[]
    bizColumns: ColumnPreview[]
  }>
}

const props = defineProps<{
  formDefinitionId?: string | number
}>()

const visible = defineModel<boolean>({ default: false })

const preview = ref<TablePreviewVO | null>(null)
const loading = ref(false)

async function loadPreview(id: string | number) {
  loading.value = true
  preview.value = null
  try {
    const res = await previewFormTable(id)
    preview.value = res.data
  } catch (e) {
    console.error('加载表结构预览失败', e)
  } finally {
    loading.value = false
  }
}

watch(
  () => [visible.value, props.formDefinitionId],
  ([vis, id]) => {
    if (vis && id) {
      loadPreview(id as string | number)
    } else if (!vis) {
      preview.value = null
    }
  },
  { immediate: true }
)
</script>
