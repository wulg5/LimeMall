<template>
  <div class="page-container">
    <div class="page-card">
      <div class="table-toolbar">
        <span class="title">秒杀管理</span>
        <el-button v-if="userStore.hasPerm('sms:flash:edit')" type="primary" :icon="Plus" @click="openDialog()">
          新增秒杀
        </el-button>
      </div>

      <load-state v-if="listError" :error="listError" @retry="load" />
      <el-table v-else v-loading="loading" :empty-text="loading ? '正在加载…' : '暂无符合条件的记录'" :data="list">
        <el-table-column prop="name" label="活动名称" min-width="180" />
        <el-table-column label="秒杀 SKU" width="150">
          <template #default="{ row }">#{{ row.skuId }}</template>
        </el-table-column>
        <el-table-column label="秒杀价" width="120">
          <template #default="{ row }"><span class="flash-price">{{ money(row.flashPrice) }}</span></template>
        </el-table-column>
        <el-table-column label="每人限购" width="100">
          <template #default="{ row }">{{ row.perUserLimit }} 件</template>
        </el-table-column>
        <el-table-column label="活动时间" min-width="220">
          <template #default="{ row }">{{ row.startTime }} ~ {{ row.endTime }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.productId && row.status === 1 ? 'danger' : 'info'">
              {{ !row.productId ? '规格已删除' : row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-if="userStore.hasPerm('sms:flash:edit')" link type="primary"
                       @click="openDialog(row)">编辑</el-button>
            <el-button v-if="userStore.hasPerm('sms:flash:delete')" link type="danger"
                       @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="!listError" class="pagination-wrapper">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="pageNum" :page-size="pageSize" @current-change="load" />
      </div>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑秒杀' : '新增秒杀'" width="560px" destroy-on-close>
      <el-form scroll-to-error ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-form-item label="商品" prop="productId">
          <el-select v-model="form.productId" filterable remote :remote-method="searchProducts"
                     :loading="productLoading" :disabled="saving" placeholder="搜索并选择商品" style="width: 100%"
                     @change="handleProductChange">
            <el-option v-for="product in productChoices" :key="product.id" :label="product.name" :value="product.id" />
            <template #empty>{{ productLoading ? '正在加载商品' : productError ? '商品加载失败' : '没有匹配的商品' }}</template>
            <template #footer>
              <el-button v-if="productError" link type="primary" @click="loadProducts(productError)">重试加载商品</el-button>
              <el-button v-else-if="products.length < productTotal" link type="primary" :loading="productLoading"
                         @click="loadProducts(productPage + 1)">加载更多商品</el-button>
            </template>
          </el-select>
        </el-form-item>
        <el-form-item label="SKU" prop="skuId">
          <el-select v-model="form.skuId" :loading="skuLoading" :disabled="!form.productId || skuLoading || saving"
                     placeholder="选择参与秒杀的规格" style="width: 100%">
            <el-option v-for="sku in skus" :key="sku.id"
                       :label="`${specsToText(sku.specs)}（售价 ${money(sku.price)}，库存 ${sku.stock}）`"
                       :value="sku.id" />
          </el-select>
          <el-button v-if="skuError" link type="primary" @click="loadSkus(form.productId)">重试加载规格</el-button>
        </el-form-item>
        <el-form-item label="活动名称" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="如：今日秒杀 · 云岚降噪耳机" />
        </el-form-item>
        <el-form-item label="秒杀价" prop="flashPrice">
          <el-input-number v-model="form.flashPrice" :min="0.01" :precision="2" :controls="false" style="width: 200px" />
          <span class="form-tip">必须低于 SKU 售价</span>
        </el-form-item>
        <el-form-item label="每人限购" prop="perUserLimit">
          <el-input-number v-model="form.perUserLimit" :min="1" :max="99" />
          <span class="form-tip">同一会员在活动期内最多可购买件数（服务端强制校验）</span>
        </el-form-item>
        <el-form-item label="活动时间" prop="timeRange">
          <el-date-picker v-model="form.timeRange" type="datetimerange" value-format="YYYY-MM-DD HH:mm:ss"
                          start-placeholder="开始时间" end-placeholder="结束时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="skuLoading" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import LoadState from '@/components/LoadState.vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { flashCreate, flashDelete, flashPage, flashProductPage, flashProductSkus, flashUpdate } from '@/api/content'
import { money, specsToText } from '@/utils/format'

const userStore = useUserStore()

const loading = ref(true)
const listError = ref(false)
let loadVersion = 0
const saving = ref(false)
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)

const dialogVisible = ref(false)
const formRef = ref()
const products = ref([])
const selectedProduct = ref(null)
const productChoices = computed(() => {
  const selected = selectedProduct.value
  return selected && !products.value.some(product => product.id === selected.id)
    ? [selected, ...products.value] : products.value
})
const productTotal = ref(0)
const productLoading = ref(false)
const productError = ref(0)
let productPage = 0
let productKeyword = ''
let productVersion = 0
const skus = ref([])
const skuLoading = ref(false)
const skuError = ref(false)
let skuVersion = 0
let requestedSkuId = null
let editVersion = 0
const form = reactive({})
const rules = {
  productId: [{ required: true, message: '请选择商品', trigger: 'change' }],
  skuId: [{ required: true, message: '请选择 SKU', trigger: 'change' }],
  name: [{ required: true, message: '请填写活动名称', trigger: 'blur' }],
  flashPrice: [{ required: true, message: '请填写秒杀价', trigger: 'blur' }],
  perUserLimit: [{ required: true, message: '请填写每人限购数量', trigger: 'blur' }],
  timeRange: [{ required: true, message: '请选择活动时间', trigger: 'change' }]
}

onMounted(load)
watch(dialogVisible, (visible) => {
  if (!visible) {
    productVersion++
    skuVersion++
  }
})

async function load() {
  const version = ++loadVersion
  loading.value = true
  listError.value = false
  try {
    const data = await flashPage({ pageNum: pageNum.value, pageSize: pageSize.value })
    if (version !== loadVersion) return
    list.value = data.records
    total.value = data.total
  } catch {
    if (version === loadVersion) listError.value = true
  } finally {
    if (version === loadVersion) loading.value = false
  }
}

function openDialog(row) {
  editVersion++
  products.value = []
  productTotal.value = 0
  productLoading.value = false
  productError.value = 0
  selectedProduct.value = row?.productId ? { id: row.productId, name: row.productName } : null
  skus.value = []
  skuLoading.value = false
  skuError.value = false
  requestedSkuId = row?.skuId ?? null
  Object.assign(form, {
    id: row?.id ?? null,
    productId: row?.productId ?? null,
    skuId: null,
    name: row?.name ?? '',
    flashPrice: row ? Number(row.flashPrice) : null,
    perUserLimit: row?.perUserLimit ?? 1,
    timeRange: row ? [row.startTime, row.endTime] : null,
    status: row?.status ?? 1
  })
  dialogVisible.value = true
  if (form.productId) loadSkus(form.productId)
}

function searchProducts(query) {
  productKeyword = query.trim()
  products.value = []
  productTotal.value = 0
  loadProducts(1)
}

async function loadProducts(page) {
  const version = ++productVersion
  productLoading.value = true
  productError.value = 0
  try {
    const data = await flashProductPage({ pageNum: page, pageSize: 20, name: productKeyword || undefined })
    if (version !== productVersion) return
    const existingIds = new Set(products.value.map(product => product.id))
    products.value = [...products.value, ...data.records.filter(product => !existingIds.has(product.id))]
    productPage = page
    productTotal.value = data.total
  } catch {
    if (version === productVersion) productError.value = page
  } finally {
    if (version === productVersion) productLoading.value = false
  }
}

function handleProductChange(productId) {
  selectedProduct.value = productChoices.value.find(product => product.id === productId) || null
  requestedSkuId = null
  loadSkus(productId)
}

async function loadSkus(productId) {
  const version = ++skuVersion
  form.skuId = null
  skus.value = []
  skuLoading.value = true
  skuError.value = false
  try {
    const options = await flashProductSkus(productId)
    if (version !== skuVersion || form.productId !== productId) return
    skus.value = options
    if (options.some(sku => sku.id === requestedSkuId)) form.skuId = requestedSkuId
  } catch {
    if (version === skuVersion) skuError.value = true
  } finally {
    if (version === skuVersion) skuLoading.value = false
  }
}

async function handleSave() {
  if (saving.value || skuLoading.value) return
  const version = editVersion
  if (!await formRef.value.validate().catch(() => false)) return
  if (version !== editVersion || !dialogVisible.value || saving.value || skuLoading.value
      || !skus.value.some(sku => sku.id === form.skuId)) return
  saving.value = true
  try {
    const payload = {
      id: form.id,
      productId: form.productId,
      name: form.name,
      skuId: form.skuId,
      flashPrice: form.flashPrice,
      perUserLimit: form.perUserLimit,
      startTime: form.timeRange[0],
      endTime: form.timeRange[1],
      status: form.status
    }
    await (form.id ? flashUpdate(payload) : flashCreate(payload))
    ElMessage.success('保存成功')
    if (version === editVersion) dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除秒杀「${row.name}」吗？`, '删除确认', { type: 'warning' })
    await flashDelete(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) { /* 取消 */ }
}
</script>

<style scoped>
.flash-price {
  color: #dc2626;
  font-weight: 600;
}

.form-tip {
  margin-left: 10px;
  font-size: 12px;
  color: #9ca3af;
}
</style>
