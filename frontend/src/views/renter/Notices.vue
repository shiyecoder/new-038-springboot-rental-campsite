<template>
  <div>
    <div class="page-head">
      <div>
        <h2>营地公告</h2>
        <p>营地维护、计费规则与押金政策的最新通知。</p>
      </div>
    </div>

    <div v-loading="loading">
      <div v-if="!rows.length && !loading" class="empty-tip">暂无公告</div>
      <div v-for="n in rows" :key="n.id" class="card" style="margin-bottom: 12px">
        <div style="display: flex; justify-content: space-between; align-items: baseline">
          <h3 style="font-size: 16px">{{ n.title }}</h3>
          <span class="small muted">{{ fmtTime(n.publishAt) }}</span>
        </div>
        <div class="small muted" style="margin-top: 8px; line-height: 1.95; white-space: pre-line">{{ n.content }}</div>
      </div>
    </div>

    <div class="pager">
      <el-pagination v-model:current-page="page" :page-size="size" :total="total" layout="total, prev, pager, next" background @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../../api'
import { fmtTime } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(6)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await api.notice.list({ page: page.value, size: size.value, targetRole: 'RENTER' })
    rows.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
