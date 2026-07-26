<template>
  <el-dialog v-model="visible" title="表单预览" width="800px" destroy-on-close>
    <FormRenderer
      v-if="schema.length > 0"
      :schema="schema"
      :form-conf="formConf"
      :readonly="true"
    />
    <div v-else style="text-align: center; color: #999; padding: 40px 0;">
      暂无表单数据
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { getFormDefinition } from '@/api/form/definition'
import FormRenderer from '@/components/FormEngine/FormRenderer.vue'

const props = defineProps<{
  formDefinitionId?: string | number
}>()

const visible = defineModel<boolean>({ default: false })

const schema = ref<any[]>([])
const formConf = ref<Record<string, any>>({})

async function loadForm(id: string | number) {
  schema.value = []
  formConf.value = {}
  try {
    const res = await getFormDefinition(id)
    const def = res.data
    if (def && def.formJson) {
      const parsed = JSON.parse(def.formJson)
      schema.value = parsed.fields || parsed.drawingList || []
      formConf.value = parsed.formConf || {}
    }
  } catch (e) {
    console.error('加载表单定义失败', e)
  }
}

watch(
  () => [visible.value, props.formDefinitionId],
  ([vis, id]) => {
    if (vis && id) {
      loadForm(id as string | number)
    } else if (!vis) {
      schema.value = []
      formConf.value = {}
    }
  },
  { immediate: true }
)
</script>
