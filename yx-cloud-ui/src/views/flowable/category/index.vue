<template>
  <div class="app-container category-page">
    <div class="category-layout">
      <!-- 左侧分类树 -->
      <div class="category-tree">
        <div class="tree-header">
          <span>分类树</span>
          <el-button size="small" type="primary" plain icon="Plus" @click="handleAdd(0)">新增</el-button>
        </div>
        <el-tree ref="treeRef" :data="treeData" node-key="id" default-expand-all highlight-current
                 :props="{ label: 'categoryName', children: 'children' }"
                 @node-click="handleNodeClick" v-loading="treeLoading">
          <template #default="{ node, data }">
            <span class="tree-node">
              <span>{{ data.categoryName }}</span>
              <span class="tree-node-actions">
                <el-button link size="small" type="primary" @click.stop="handleAdd(data.id)">
                  <el-icon><Plus /></el-icon>
                </el-button>
                <el-button link size="small" type="danger" @click.stop="handleDelete(data)">
                  <el-icon><Delete /></el-icon>
                </el-button>
              </span>
            </span>
          </template>
        </el-tree>
      </div>

      <!-- 右侧编辑表单 -->
      <div class="category-form">
        <div class="form-header">{{ currentId ? '编辑分类' : '新增分类' }}</div>
        <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" style="max-width: 400px;">
          <el-form-item label="分类名称" prop="categoryName">
            <el-input v-model="form.categoryName" placeholder="请输入分类名称" />
          </el-form-item>
          <el-form-item label="分类编码" prop="categoryCode">
            <el-input v-model="form.categoryCode" placeholder="请输入分类编码" :disabled="!!currentId" />
          </el-form-item>
          <el-form-item label="上级分类">
            <el-tree-select v-model="form.parentId" :data="treeDataWithRoot" :props="{ label: 'categoryName', value: 'id', children: 'children' }"
                            check-strictly placeholder="顶级分类" clearable style="width: 100%;" />
          </el-form-item>
          <el-form-item label="排序号">
            <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
          </el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="form.status">
              <el-radio value="normal">正常</el-radio>
              <el-radio value="disabled">停用</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
            <el-button @click="resetForm">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts" name="FlowableCategory">
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete } from '@element-plus/icons-vue'
import { getCategoryTree, createCategory, updateCategory, deleteCategory } from '@/api/flowable/category'

const treeRef = ref<any>(null)
const formRef = ref<any>(null)
const treeData = ref<any[]>([])
const treeLoading = ref(false)
const saving = ref(false)
const currentId = ref<number | null>(null)

const form = ref({
  categoryName: '', categoryCode: '', parentId: 0 as number, sortOrder: 0, status: 'normal'
})

const rules = {
  categoryName: [{ required: true, message: '请输入分类名称', trigger: 'blur' }],
  categoryCode: [{ required: true, message: '请输入分类编码', trigger: 'blur' }]
}

const treeDataWithRoot = computed(() => [{ id: 0, categoryName: '顶级分类', children: treeData.value }])

async function loadTree() {
  treeLoading.value = true
  try {
    const res = await getCategoryTree()
    treeData.value = res.data || []
  } catch { treeData.value = [] }
  finally { treeLoading.value = false }
}

function handleNodeClick(data: any) {
  currentId.value = data.id
  form.value = {
    categoryName: data.categoryName, categoryCode: data.categoryCode,
    parentId: data.parentId || 0, sortOrder: data.sortOrder || 0, status: data.status || 'normal'
  }
}

function handleAdd(parentId: number) {
  currentId.value = null
  form.value = { categoryName: '', categoryCode: '', parentId, sortOrder: 0, status: 'normal' }
  formRef.value?.resetFields()
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (currentId.value) {
      await updateCategory(currentId.value, form.value)
      ElMessage.success('更新成功')
    } else {
      await createCategory(form.value)
      ElMessage.success('创建成功')
    }
    loadTree()
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  } finally { saving.value = false }
}

function handleDelete(data: any) {
  ElMessageBox.confirm(`确认删除分类"${data.categoryName}"？`, '确认', { type: 'warning' })
    .then(() => deleteCategory(data.id))
    .then(() => { ElMessage.success('删除成功'); loadTree() })
    .catch(() => {})
}

function resetForm() {
  currentId.value = null
  form.value = { categoryName: '', categoryCode: '', parentId: 0, sortOrder: 0, status: 'normal' }
  formRef.value?.resetFields()
}

loadTree()
</script>

<style scoped>
.category-layout { display: flex; gap: 16px; height: calc(100vh - 120px); }
.category-tree { width: 280px; border: 1px solid var(--el-border-color-light); border-radius: 4px; overflow: auto; }
.tree-header { display: flex; justify-content: space-between; align-items: center; padding: 10px 12px; border-bottom: 1px solid var(--el-border-color-lighter); font-weight: 600; }
.category-form { flex: 1; padding: 16px; }
.form-header { font-size: 16px; font-weight: 600; margin-bottom: 16px; }
.tree-node { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.tree-node-actions { display: none; }
.el-tree-node__content:hover .tree-node-actions { display: inline-flex; }
</style>
