<template>
  <div>
    <div class="page-head">
      <div>
        <h2>验车记录</h2>
        <p>取车与还车各一次验车，是损伤定责依据；还车照片需与取车同角度，便于对比。</p>
      </div>
    </div>

    <TablePage :columns="columns" :fetch="api.store.inspections" :filters="filters">
      <template #type="{ row }">
        <el-tag :type="row.type === 1 ? 'primary' : 'warning'" size="small" effect="light">
          {{ row.type === 1 ? '取车验车' : '还车验车' }}
        </el-tag>
      </template>
      <template #order="{ row }">
        <span class="mono">{{ row.orderNo }}</span>
      </template>
      <template #meter="{ row }">
        <div class="small">{{ row.mileage }} km</div>
        <div class="small muted">油量 {{ row.fuel }}%</div>
      </template>
      <template #damage="{ row }">
        <div class="small">{{ row.damages || '无新增损伤' }}</div>
        <div v-if="row.damageFee > 0" class="small price">定损 ¥{{ money(row.damageFee) }}</div>
      </template>
      <template #images="{ row }">
        <div style="display: flex; gap: 4px">
          <img
            v-for="(img, i) in row.images || []"
            :key="i"
            :src="img"
            style="width: 40px; height: 30px; object-fit: cover; border-radius: 4px; cursor: zoom-in"
            @click="preview(img)"
          />
        </div>
      </template>
    </TablePage>

    <el-dialog v-model="visible" title="验车照片" width="720px">
      <img :src="imgUrl" style="width: 100%; border-radius: 8px" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import TablePage from '../../components/TablePage.vue'
import { api } from '../../api'
import { fmtTime, money } from '../../utils/format'

const visible = ref(false)
const imgUrl = ref('')

const filters = [
  {
    key: 'type',
    type: 'select',
    label: '验车环节',
    options: [
      { value: 1, label: '取车验车' },
      { value: 2, label: '还车验车' }
    ]
  }
]

const columns = [
  { label: '环节', slot: 'type', minWidth: 100 },
  { label: '订单号', slot: 'order', minWidth: 160 },
  { label: '里程 / 油量', slot: 'meter', minWidth: 110 },
  { label: '损伤与定损', slot: 'damage', minWidth: 200 },
  { label: '照片', slot: 'images', minWidth: 180, tooltip: false },
  { label: '验车时间', prop: 'inspectTime', minWidth: 150, formatter: (r) => fmtTime(r.inspectTime) }
]

function preview(url) {
  imgUrl.value = url
  visible.value = true
}
</script>
