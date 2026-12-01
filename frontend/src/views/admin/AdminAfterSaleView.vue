<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title" style="margin: 0">售后介入</h2>
      <span class="timeout-hint">商家 {{ timeoutHours }} 小时内未处理将自动转平台介入</span>
    </div>

    <div class="card">
      <div class="filter-bar">
        <select v-model="filters.status" class="form-control" @change="reload">
          <option value="">全部状态</option>
          <option value="0">待审核</option>
          <option value="5">平台介入中</option>
          <option value="4">已驳回</option>
          <option value="1">审核通过</option>
          <option value="2">处理中</option>
          <option value="3">已完成</option>
        </select>
        <input v-model="filters.keyword" class="form-control" placeholder="搜索售后单号" @keyup.enter="reload" />
        <label class="check-line">
          <input v-model="filters.overdueOnly" type="checkbox" @change="reload" />
          只看超时未处理
        </label>
        <button class="btn btn-primary" @click="reload">查询</button>
      </div>

      <div class="table-wrap" v-if="list.length">
        <table class="data-table">
          <thead>
            <tr>
              <th>售后单号</th>
              <th>订单编号</th>
              <th>买家</th>
              <th>商家</th>
              <th>类型</th>
              <th>申请金额</th>
              <th>申请时间</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="a in list" :key="a.id">
              <td>{{ a.afterSaleNo }}</td>
              <td>{{ a.orderNo || '-' }}</td>
              <td>{{ a.userName || '-' }}</td>
              <td>{{ a.merchantName || '-' }}</td>
              <td>{{ a.typeText || '-' }}</td>
              <td class="price">{{ formatMoney(a.amount) }}</td>
              <td>
                {{ formatDateTime(a.createTime) }}
                <span v-if="a.overdue" class="tag tag-danger">已超时 {{ a.overdueHours }}h</span>
              </td>
              <td><span class="tag" :class="'tag-' + statusType(a.status)">{{ statusText(a.status) }}</span></td>
              <td class="op-cell">
                <button v-if="canIntervene(a)" class="btn btn-outline btn-sm" @click="doIntervene(a)">介入</button>
                <button v-if="canArbitrate(a)" class="btn btn-primary btn-sm" @click="openArbitrate(a)">裁决</button>
                <span v-if="!canIntervene(a) && !canArbitrate(a)">-</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EmptyState v-else text="暂无售后数据" />
      <Pagination
        :pageNum="pagination.pageNum" :pageSize="pagination.pageSize"
        :total="pagination.total" :pages="pagination.pages"
        @change="onPageChange"
      />
    </div>

    <!-- 平台裁决弹窗 -->
    <div class="dialog-mask" v-if="dialogVisible" @click.self="dialogVisible = false">
      <div class="small-dialog">
        <div class="dialog-title">平台裁决</div>
        <div class="form-body">
          <div class="info-block">
            <div><span>售后单号</span>{{ current.afterSaleNo }}</div>
            <div><span>买家 / 商家</span>{{ current.userName || '-' }} / {{ current.merchantName || '-' }}</div>
            <div><span>售后原因</span>{{ current.reason || '-' }}</div>
            <div><span>申请金额</span>{{ formatMoney(current.amount) }}</div>
          </div>
          <div class="form-group">
            <label class="form-label">裁决意见 *</label>
            <textarea v-model="form.remark" class="form-control" placeholder="填写裁决依据与处理意见"></textarea>
          </div>
          <div class="form-error" v-if="error">{{ error }}</div>
        </div>
        <div class="dialog-footer">
          <button class="btn btn-plain" @click="dialogVisible = false">取消</button>
          <button class="btn btn-danger" :disabled="submitting" @click="submitArbitrate('REJECT')">驳回归还</button>
          <button class="btn btn-primary" :disabled="submitting" @click="submitArbitrate('APPROVE')">同意售后</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import {
  getAdminAfterSales, interveneAfterSale, arbitrateAfterSale, getAfterSaleTimeoutConfig
} from '../../api/admin'
import { AFTERSALE_STATUS, AFTERSALE_STATUS_TYPE, textOf, typeOf } from '../../utils/enums'
import { formatMoney, formatDateTime } from '../../utils/format'
import { notifySuccess, notifyError } from '../../utils/request'
import EmptyState from '../../components/EmptyState.vue'
import Pagination from '../../components/Pagination.vue'

const filters = reactive({ status: '', keyword: '', overdueOnly: false })
const pagination = reactive({ pageNum: 1, pageSize: 10, total: 0, pages: 1 })
const list = ref([])
const timeoutHours = ref(48)

const dialogVisible = ref(false)
const submitting = ref(false)
const error = ref('')
const current = ref({})
const form = reactive({ remark: '' })

const statusText = (s) => textOf(AFTERSALE_STATUS, s)
const statusType = (s) => typeOf(AFTERSALE_STATUS_TYPE, s, 'info')
const canIntervene = (a) => a.status === 0 || a.status === 4
const canArbitrate = (a) => a.status === 0 || a.status === 4 || a.status === 5

async function loadList() {
  const params = { pageNum: pagination.pageNum, pageSize: pagination.pageSize }
  if (filters.status !== '') params.status = Number(filters.status)
  if (filters.keyword) params.keyword = filters.keyword
  if (filters.overdueOnly) params.overdueOnly = true
  try {
    const res = await getAdminAfterSales(params)
    list.value = res.list || []
    pagination.total = res.total || 0
    pagination.pages = res.pages || 1
  } catch (e) {
    list.value = []
  }
}
function reload() {
  pagination.pageNum = 1
  loadList()
}
function onPageChange(p) {
  pagination.pageNum = p
  loadList()
}

async function doIntervene(a) {
  try {
    await interveneAfterSale(a.id, { remark: '商家超时未处理，平台介入' })
    notifySuccess('已转平台介入')
    loadList()
  } catch (e) {
    notifyError(e.message || '操作失败')
  }
}

function openArbitrate(a) {
  current.value = a
  form.remark = ''
  error.value = ''
  dialogVisible.value = true
}
async function submitArbitrate(action) {
  if (!form.remark.trim()) {
    error.value = '请填写裁决意见'
    return
  }
  submitting.value = true
  try {
    await arbitrateAfterSale(current.value.id, { action, handleRemark: form.remark })
    notifySuccess(action === 'APPROVE' ? '已裁决同意售后' : '已裁决驳回')
    dialogVisible.value = false
    loadList()
  } catch (e) {
    error.value = e.message || '操作失败'
  } finally {
    submitting.value = false
  }
}

async function loadConfig() {
  try {
    const res = await getAfterSaleTimeoutConfig()
    if (res && res.timeoutHours) timeoutHours.value = res.timeoutHours
  } catch (e) {}
}

onMounted(() => {
  loadConfig()
  loadList()
})
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}
.timeout-hint {
  color: var(--text-light);
  font-size: 13px;
}
.check-line {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--text-secondary);
}
.op-cell {
  white-space: nowrap;
}
.op-cell .btn + .btn {
  margin-left: 6px;
}
.small-dialog {
  width: 100%;
  max-width: 520px;
  background: #fff;
  border-radius: 12px;
}
.dialog-title {
  padding: 20px 24px;
  font-size: 17px;
  font-weight: 700;
  border-bottom: 1px solid var(--border);
}
.form-body {
  padding: 20px 24px;
}
.info-block {
  background: #f9fafb;
  border-radius: 8px;
  padding: 14px 16px;
  margin-bottom: 16px;
}
.info-block > div {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 5px 0;
}
.info-block span:first-child {
  color: var(--text-light);
  min-width: 90px;
  flex-shrink: 0;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 16px 24px;
  border-top: 1px solid var(--border);
}
</style>
