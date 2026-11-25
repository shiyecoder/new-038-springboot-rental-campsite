<template>
  <div>
    <div class="page-head">
      <div>
        <h2>找房车</h2>
        <p>选择取还车日期后，档期冲突的车辆会自动标记为不可租；下单即锁档期。</p>
      </div>
    </div>

    <div class="card" style="margin-bottom: 16px">
      <div class="toolbar" style="margin-bottom: 0">
        <el-date-picker
          v-model="range"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="取车日期"
          end-placeholder="还车日期"
          style="width: 280px"
          @change="reload(1)"
        />
        <el-select v-model="query.category" placeholder="车型分类" clearable @change="reload(1)">
          <el-option v-for="c in ['自行式', '拖挂式', '越野房车', '轻卡']" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="query.seats" placeholder="核载人数" clearable @change="reload(1)">
          <el-option label="4 座及以上" :value="4" />
          <el-option label="5 座及以上" :value="5" />
          <el-option label="6 座及以上" :value="6" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="车型 / 车牌" clearable style="width: 200px" @keyup.enter="reload(1)" />
        <el-button type="primary" @click="reload(1)">查询</el-button>
        <div class="spacer"></div>
        <span class="small muted">共 {{ total }} 台可租车辆</span>
      </div>
    </div>

    <div v-loading="loading" class="rv-grid">
      <div v-for="r in rows" :key="r.id" class="rv-card" @click="go(r)">
        <div class="rv-cover">
          <img :src="r.coverImage" :alt="r.model" />
          <span v-if="!r.available" class="tag-soft" style="position: absolute; margin: 10px; background: #f3d6cf; color: #c0563f">档期已占</span>
        </div>
        <div class="rv-body">
          <div class="rv-name">{{ r.model }}</div>
          <div class="rv-meta">
            <span>{{ r.plateNo }}</span>
            <span>{{ r.seats }} 座 · {{ r.beds }} 床</span>
          </div>
          <div class="rv-meta"><span>{{ r.campName || '营地待定' }}</span></div>
          <div class="rv-foot">
            <div><span class="price" style="font-size: 18px">¥{{ money(r.dailyPrice) }}</span><span class="small muted"> /天</span></div>
            <el-button size="small" type="primary" plain :disabled="!r.available">查看详情</el-button>
          </div>
        </div>
      </div>
    </div>

    <div v-if="!loading && !rows.length" class="empty-tip">没有符合条件的车辆，换个日期或筛选条件试试</div>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../../api'
import { money } from '../../utils/format'

const router = useRouter()
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const range = ref(null)
const query = reactive({ page: 1, size: 9, category: '', seats: null, keyword: '', startDate: '', endDate: '' })

async function load() {
  loading.value = true
  try {
    const data = await api.rv.list({
      ...query,
      startDate: range.value ? range.value[0] : undefined,
      endDate: range.value ? range.value[1] : undefined
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function reload(page) {
  query.page = page || 1
  load()
}

function go(r) {
  router.push({
    path: '/renter/rv/' + r.id,
    query: range.value ? { startDate: range.value[0], endDate: range.value[1] } : {}
  })
}

onMounted(load)
</script>
