<template>
  <div class="page-container">
    <div class="sale-hero">
      <div>
        <h1 class="sale-title">临期特卖专区</h1>
        <p class="sale-sub">临近保质期的优质水果限时折扣，低价捡漏的同时减少食物浪费</p>
      </div>
      <div class="sale-badge">智能定价 · 每日更新</div>
    </div>

    <div class="sale-tip" v-if="list.length">
      <span class="tip-dot"></span>
      系统根据保质期与库存自动生成折扣：剩余 4-7 天 85 折，1-3 天 7 折，当日到期 5 折。下单即按折后价结算。
    </div>

    <div class="sale-grid" v-if="list.length">
      <div class="sale-card" v-for="s in list" :key="s.id">
        <router-link :to="'/product/' + s.productId" class="sale-img">
          <img :src="s.mainImage" :alt="s.productName" />
          <span class="sale-discount">{{ s.discountPercent || Math.round(s.salePrice / s.originalPrice * 100) }}折</span>
          <span class="sale-countdown" v-if="s.remainingDays === 0">今日到期</span>
        </router-link>
        <div class="sale-body">
          <div class="sale-name">{{ s.productName }}</div>
          <div class="sale-origin">{{ s.origin || '产地直发' }} · 剩余 {{ s.remainingDays }} 天</div>
          <FreshnessBar
            :remaining-days="s.remainingDays"
            :freshness-percent="s.remainingDays != null && s.shelfLifeDays ? Math.round(s.remainingDays / s.shelfLifeDays * 100) : 0"
            :production-date="s.productionDate"
            :shelf-life-days="s.shelfLifeDays"
          />
          <div class="sale-price-row">
            <span class="sale-price">{{ formatMoney(s.salePrice) }}</span>
            <span class="sale-original">{{ formatMoney(s.originalPrice) }}</span>
            <span class="sale-unit">/{{ s.unit || '斤' }}</span>
            <span class="sale-stock">库存 {{ s.stock }}</span>
          </div>
          <div class="sale-reason">{{ s.reason }}</div>
          <router-link :to="'/product/' + s.productId" class="btn btn-accent sale-btn">立即抢购</router-link>
        </div>
      </div>
    </div>
    <EmptyState v-else text="当前暂无临期特卖商品，商品临期时系统会自动上架" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getFlashSales } from '../../api/user'
import { formatMoney } from '../../utils/format'
import EmptyState from '../../components/EmptyState.vue'
import FreshnessBar from '../../components/FreshnessBar.vue'

const list = ref([])

async function load() {
  try {
    list.value = await getFlashSales({ limit: 30 }) || []
  } catch (e) {
    list.value = []
  }
}

onMounted(load)
</script>

<style scoped>
.sale-hero {
  display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 16px;
  background: linear-gradient(135deg, #e07b39, #eaa04f); color: #fff;
  border-radius: 16px; padding: 32px 40px; margin-bottom: 20px;
}
.sale-title { font-size: 26px; margin-bottom: 6px; }
.sale-sub { font-size: 14px; opacity: 0.92; }
.sale-badge { background: rgba(255,255,255,0.2); padding: 8px 14px; border-radius: 20px; font-size: 13px; }
.sale-tip { background: #fff8f0; border: 1px solid #f5d9b8; color: #a35b1f; border-radius: 8px; padding: 10px 14px; font-size: 13px; margin-bottom: 20px; display: flex; align-items: center; gap: 8px; }
.tip-dot { width: 8px; height: 8px; background: #e07b39; border-radius: 50%; flex: none; }
.sale-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 18px; }
.sale-card { background: #fff; border-radius: var(--radius); overflow: hidden; box-shadow: var(--shadow); }
.sale-img { position: relative; display: block; height: 160px; overflow: hidden; }
.sale-img img { width: 100%; height: 100%; object-fit: cover; }
.sale-discount { position: absolute; top: 8px; left: 8px; background: #d0453b; color: #fff; padding: 3px 10px; border-radius: 6px; font-weight: 700; font-size: 14px; }
.sale-countdown { position: absolute; top: 8px; right: 8px; background: rgba(0,0,0,0.6); color: #fff; padding: 3px 8px; border-radius: 6px; font-size: 11px; }
.sale-body { padding: 14px; }
.sale-name { font-size: 15px; font-weight: 600; }
.sale-origin { font-size: 12px; color: var(--text-light); margin: 4px 0 10px; }
.sale-price-row { display: flex; align-items: baseline; gap: 6px; margin: 12px 0 6px; }
.sale-price { font-size: 20px; font-weight: 700; color: #d0453b; }
.sale-original { font-size: 13px; color: var(--text-light); text-decoration: line-through; }
.sale-unit { font-size: 12px; color: var(--text-light); }
.sale-stock { margin-left: auto; font-size: 12px; color: var(--text-light); }
.sale-reason { font-size: 12px; color: #a35b1f; background: #fff8f0; border-radius: 6px; padding: 6px 8px; margin-bottom: 10px; }
.sale-btn { width: 100%; text-align: center; display: block; }
</style>
