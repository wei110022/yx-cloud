<template>
  <el-dialog title="选择退回节点" v-model="visible" width="450px" append-to-body destroy-on-close>
    <div v-loading="loading">
      <el-radio-group v-model="selectedNodeKey" v-if="nodeList.length > 0">
        <el-radio v-for="node in nodeList" :key="node.id || node.taskDefinitionKey"
                  :label="node.id || node.taskDefinitionKey" class="back-node-radio">
          {{ node.name || node.taskName || node.id }}
          <span class="node-id-hint">({{ node.id || node.taskDefinitionKey }})</span>
        </el-radio>
      </el-radio-group>
      <el-empty v-else description="无可退回节点" :image-size="60" />
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="handleConfirm" :disabled="!selectedNodeKey">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { getBackNodes } from '@/api/flowable/flow'

interface Props {
  taskId: string
}

const props = defineProps<Props>()
const emit = defineEmits<{
  (e: 'confirm', nodeKey: string): void
}>()

const visible = defineModel<boolean>({ default: false })

const loading = ref(false)
const nodeList = ref<any[]>([])
const selectedNodeKey = ref('')

async function loadNodes() {
  if (!props.taskId) return
  loading.value = true
  try {
    const res = await getBackNodes(props.taskId, 'back')
    nodeList.value = res.data || []
  } catch { nodeList.value = [] }
  finally { loading.value = false }
}

function handleConfirm() {
  if (selectedNodeKey.value) {
    emit('confirm', selectedNodeKey.value)
    visible.value = false
  }
}

watch(visible, (val) => {
  if (val) {
    selectedNodeKey.value = ''
    nodeList.value = []
    loadNodes()
  }
})
</script>

<style scoped>
.back-node-radio { display: block; margin: 8px 0; }
.node-id-hint { color: #909399; font-size: 12px; margin-left: 4px; }
</style>
