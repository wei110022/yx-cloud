<template>
  <div class="el-tag-box">
    <el-tag
      v-for="tag in dynamicTags"
      :key="tag"
      closable
      :hit="true"
      :disable-transitions="false"
      @close="handleClose(tag)"
    >
      {{ tag }}
    </el-tag>
    <el-input
      v-if="inputVisible"
      ref="saveTagInput"
      v-model="inputValue"
      class="input-new-tag"
      size="small"
      @keyup.enter="handleInputConfirm"
      @blur="handleInputConfirm"
    />
    <el-button v-else class="button-new-tag" size="small" @click="showInput">添加</el-button>
  </div>
</template>

<script setup lang="ts">
import { ElInput } from 'element-plus'

interface Props {
  getdynamicTags?: string[]
}

const props = withDefaults(defineProps<Props>(), {
  getdynamicTags: () => []
})

const emit = defineEmits<{
  getCandidateUsers: [tags: string[]]
}>()

const dynamicTags = ref<string[]>([])
const inputVisible = ref(false)
const inputValue = ref('')
const saveTagInput = ref<InstanceType<typeof ElInput> | null>(null)

watch(
  () => props.getdynamicTags,
  (val) => {
    dynamicTags.value = val ? [...val] : []
  },
  { deep: true, immediate: true }
)

const handleClose = (tag: string) => {
  dynamicTags.value.splice(dynamicTags.value.indexOf(tag), 1)
  emit('getCandidateUsers', dynamicTags.value)
}

const showInput = () => {
  inputVisible.value = true
  nextTick(() => {
    saveTagInput.value?.focus()
  })
}

const handleInputConfirm = () => {
  if (inputValue.value) {
    dynamicTags.value.push(inputValue.value)
  }
  emit('getCandidateUsers', dynamicTags.value)
  inputVisible.value = false
  inputValue.value = ''
}
</script>

<style scoped lang="scss">
.el-tag-box {
  position: relative;

  .el-tag {
    margin-bottom: 5px;
    width: 100%;
    position: relative;
    display: block;
  }
}

.button-new-tag {
  margin-left: 10px;
  height: 32px;
  line-height: 30px;
  padding-top: 0;
  padding-bottom: 0;
}

.input-new-tag {
  width: 90px;
  margin-left: 10px;
  vertical-align: bottom;
}
</style>
