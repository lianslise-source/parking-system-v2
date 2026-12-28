<template>
  <el-container class="app">
    <el-header class="header">车辆停放收费管理系统</el-header>
    <el-main>
      <el-tabs v-model="tab">
        <el-tab-pane label="车辆入场" name="entry">
          <el-form :inline="true">
            <el-form-item label="空闲车位">
              <el-select v-model="entry.spaceId" placeholder="选择车位">
                <el-option v-for="s in freeSpaces" :key="s.id" :label="s.spaceNo" :value="s.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="车牌号">
              <el-input v-model="entry.plateNo" placeholder="赣A12345" style="width:160px" />
            </el-form-item>
            <el-form-item label="入场时间">
              <el-input v-model="entry.entryTime" placeholder="留空为当前时间" style="width:170px" />
            </el-form-item>
            <el-button type="primary" @click="doEntry">登记入场</el-button>
          </el-form>
          <el-table :data="inPark" border>
            <el-table-column prop="id" label="编号" width="70" />
            <el-table-column prop="plateNo" label="车牌号" />
            <el-table-column prop="spaceNo" label="车位号" />
            <el-table-column prop="entryTime" label="入场时间" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="车辆出场" name="exit">
          <el-form :inline="true">
            <el-form-item label="在场车辆">
              <el-select v-model="exit.recordId" placeholder="选择车辆" style="width:260px">
                <el-option v-for="r in inPark" :key="r.id" :label="`${r.plateNo}（${r.spaceNo}）`" :value="r.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="单价(元/小时)">
              <el-input-number v-model="exit.unitPrice" :min="0.1" :step="0.5" />
            </el-form-item>
            <el-button type="primary" @click="doExit">确认出场</el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="记录查询" name="query">
          <el-form :inline="true">
            <el-form-item label="车牌号">
              <el-input v-model="query.plateNo" placeholder="模糊查询" style="width:180px" />
            </el-form-item>
            <el-button type="primary" @click="loadRecords">查询</el-button>
            <el-button @click="query.plateNo=''; loadRecords()">全部</el-button>
          </el-form>
          <el-table :data="records" border>
            <el-table-column prop="id" label="编号" width="70" />
            <el-table-column prop="plateNo" label="车牌号" />
            <el-table-column prop="spaceNo" label="车位号" />
            <el-table-column prop="entryTime" label="入场时间" />
            <el-table-column prop="exitTime" label="出场时间" />
            <el-table-column prop="durationMinutes" label="时长(分钟)" />
            <el-table-column prop="fee" label="费用(元)" />
            <el-table-column label="操作" width="90">
              <template #default="scope">
                <el-button link type="danger" @click="deleteRecord(scope.row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="统计与排序" name="stats">
          <el-descriptions :column="4" border style="margin-bottom:16px">
            <el-descriptions-item label="今日收费总额">{{ stats.todaySum }} 元</el-descriptions-item>
            <el-descriptions-item label="在场车辆">{{ stats.inParkCount }}</el-descriptions-item>
            <el-descriptions-item label="空闲车位">{{ stats.freeCount }}</el-descriptions-item>
            <el-descriptions-item label="总车位数">{{ stats.totalCount }}</el-descriptions-item>
          </el-descriptions>
          <el-button type="primary" @click="loadSorted">按停放时长排序</el-button>
          <el-table :data="sorted" border>
            <el-table-column prop="plateNo" label="车牌号" />
            <el-table-column prop="spaceNo" label="车位号" />
            <el-table-column prop="entryTime" label="入场时间" />
            <el-table-column prop="exitTime" label="出场时间" />
            <el-table-column prop="durationMinutes" label="时长(分钟)" />
            <el-table-column prop="fee" label="费用(元)" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="车位管理" name="space">
          <el-form :inline="true">
            <el-form-item label="车位号">
              <el-input v-model="spaceNo" placeholder="如 A01" style="width:140px" />
            </el-form-item>
            <el-button type="primary" @click="addSpace">新增车位</el-button>
          </el-form>
          <el-table :data="spaces" border>
            <el-table-column prop="id" label="编号" width="70" />
            <el-table-column prop="spaceNo" label="车位号" />
            <el-table-column label="状态">
              <template #default="scope">{{ scope.row.status === 0 ? '空闲' : '占用' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="scope">
                <el-button link type="danger" :disabled="scope.row.status === 1" @click="deleteSpace(scope.row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from './api'

const tab = ref('entry')
const spaces = ref([])
const inPark = ref([])
const records = ref([])
const sorted = ref([])
const stats = ref({ todaySum: 0, inParkCount: 0, freeCount: 0, totalCount: 0 })
const spaceNo = ref('')
const entry = ref({ spaceId: null, plateNo: '', entryTime: '' })
const exit = ref({ recordId: null, unitPrice: 5 })
const query = ref({ plateNo: '' })

const freeSpaces = computed(() => spaces.value.filter(s => s.status === 0))

async function loadSpaces() { spaces.value = (await api.get('/spaces')).data }
async function loadInPark() { inPark.value = (await api.get('/records/in-park')).data }
async function loadRecords() { records.value = (await api.get('/records', { params: { plateNo: query.value.plateNo || undefined } })).data }
async function loadSorted() { sorted.value = (await api.get('/records/sorted')).data }
async function loadStats() { stats.value = (await api.get('/stats/today')).data }

async function doEntry() {
  if (!entry.value.spaceId || !entry.value.plateNo) return ElMessage.warning('请选择车位并填写车牌号')
  await api.post('/entry', entry.value)
  ElMessage.success('入场登记成功')
  entry.value.plateNo = ''
  await Promise.all([loadSpaces(), loadInPark()])
}

async function doExit() {
  if (!exit.value.recordId) return ElMessage.warning('请选择在场车辆')
  const data = await api.post('/exit', exit.value)
  ElMessage.success(`计费完成：停放 ${data.data.durationMinutes} 分钟，费用 ${data.data.fee} 元`)
  await Promise.all([loadSpaces(), loadInPark(), loadStats()])
}

async function deleteRecord(id) {
  await ElMessageBox.confirm('确认删除该记录吗？', '提示')
  await api.delete(`/records/${id}`)
  ElMessage.success('删除成功')
  await Promise.all([loadRecords(), loadInPark(), loadSpaces(), loadStats()])
}

async function addSpace() {
  if (!spaceNo.value.trim()) return ElMessage.warning('请输入车位号')
  await api.post('/spaces', { spaceNo: spaceNo.value })
  ElMessage.success('新增成功')
  spaceNo.value = ''
  await loadSpaces()
}

async function deleteSpace(id) {
  await ElMessageBox.confirm('确认删除该车位吗？', '提示')
  await api.delete(`/spaces/${id}`)
  ElMessage.success('删除成功')
  await Promise.all([loadSpaces(), loadStats()])
}

onMounted(async () => {
  await Promise.all([loadSpaces(), loadInPark(), loadRecords(), loadStats()])
})
</script>

<style>
.app { max-width: 1080px; margin: 0 auto; }
.header { font-size: 20px; font-weight: bold; line-height: 60px; color: #1f4e9c; }
</style>
