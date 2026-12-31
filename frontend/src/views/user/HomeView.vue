<template>
  <div class="page-container">
    <!-- 搜索横幅 -->
    <section class="hero">
      <div class="hero-text">
        <h1>新鲜水果，产地直达</h1>
        <p>应季好果，智能推荐，守护您的每一口新鲜</p>
      </div>
      <div class="hero-search">
        <input v-model="keyword" class="search-input" placeholder="搜索想买的水果，如：赣南脐橙" @keyup.enter="goSearch" />
        <button class="btn btn-accent" @click="goSearch">搜索</button>
      </div>
    </section>

    <!-- 分类导航 -->
    <section class="section">
      <div class="section-head">
        <h2 class="section-title">商品分类</h2>
        <router-link to="/category" class="section-more">查看全部 ></router-link>
      </div>
      <div class="category-grid" v-if="categories.length">
        <router-link
          v-for="c in categories"
          :key="c.id"
          :to="{ path: '/category', query: { id: c.id } }"
          class="category-item"
        >
          <span class="category-icon">{{ c.icon || (c.name || '果').slice(0, 1) }}</span>
          <span class="category-name">{{ c.name }}</span>
          <span class="category-count">{{ categoryCounts[c.id] ?? 0 }} 款</span>
        </router-link>
      </div>
      <EmptyState v-else text="暂无分类数据" />
    </section>

    <!-- 临期特卖入口 -->
    <section class="section">
      <div class="flash-entry">
        <div class="flash-entry-text">
          <h2>临期特卖 · 限时折扣</h2>
          <p>系统智能定价，低价好果，减少浪费</p>
        </div>
        <router-link to="/flash-sale" class="btn btn-accent">进入专区 ></router-link>
      </div>
    </section>

    <!-- 复购提醒 -->
    <section class="section" v-if="repurchaseList.length">
      <div class="section-head">
        <h2 class="section-title">该补货了</h2>
        <span class="recommend-hint">根据您的购买周期智能提醒</span>
      </div>
      <div class="repurchase-list">
        <div class="repurchase-item" v-for="r in repurchaseList" :key="r.productId">
          <router-link :to="'/product/' + r.productId" class="repurchase-img">
            <img :src="r.mainImage" :alt="r.productName" />
          </router-link>
          <div class="repurchase-info">
            <div class="repurchase-name">{{ r.productName }}</div>
            <div class="repurchase-reason">{{ r.reason }}</div>
          </div>
          <router-link :to="'/product/' + r.productId" class="btn btn-outline btn-sm">去购买</router-link>
        </div>
      </div>
    </section>

    <!-- 个性化推荐 -->
    <section class="section">
      <div class="section-head">
        <h2 class="section-title">为您推荐</h2>
        <span class="recommend-hint">{{ user.isLoggedIn ? '基于您的偏好智能推荐' : '热门好果推荐' }}</span>
      </div>
      <div class="product-grid" v-if="recommendList.length">
        <ProductCard v-for="p in recommendList" :key="p.productId || p.id" :product="normalizeProduct(p)" />
      </div>
      <EmptyState v-else text="暂无推荐商品" />
    </section>

    <!-- 热销榜单 -->
    <section class="section">
      <div class="section-head">
        <h2 class="section-title">热销水果</h2>
        <router-link to="/category" class="section-more">更多好果 ></router-link>
      </div>
      <div class="product-grid" v-if="hotProducts.length">
        <ProductCard v-for="p in hotProducts" :key="p.id" :product="p" />
      </div>
      <EmptyState v-else text="暂无商品，去看看其他分类吧" />
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getCategories, getProducts, getRecommendations, getRepurchaseReminders } from '../../api/user'
import { useUserStore } from '../../store'
import ProductCard from '../../components/ProductCard.vue'
import EmptyState from '../../components/EmptyState.vue'

const router = useRouter()
const user = useUserStore()
const keyword = ref('')
const categories = ref([])
const categoryCounts = ref({})
const recommendList = ref([])
const hotProducts = ref([])
const repurchaseList = ref([])

function normalizeProduct(p) {
  return {
    id: p.productId || p.id,
    name: p.name,
    subtitle: p.subtitle,
    mainImage: p.mainImage,
    price: p.price,
    originalPrice: p.originalPrice,
    unit: p.unit,
    origin: p.origin,
    salesCount: p.salesCount,
    merchantName: p.merchantName,
    stock: p.stock,
    reason: p.reason,
    remainingDays: p.remainingDays,
    freshnessPercent: p.freshnessPercent,
    flashSaleId: p.flashSaleId,
    flashSalePrice: p.flashSalePrice
  }
}

function goSearch() {
  router.push({ path: '/category', query: { keyword: keyword.value } })
}

async function loadData() {
  try {
    const cats = await getCategories({ parentId: 0 })
    categories.value = Array.isArray(cats) ? cats : cats.list || []
    const pairs = await Promise.all(categories.value.map(async (c) => {
      try {
        const res = await getProducts({ categoryId: c.id, pageNum: 1, pageSize: 1 })
        return [c.id, res.total || 0]
      } catch (e) {
        return [c.id, 0]
      }
    }))
    categoryCounts.value = Object.fromEntries(pairs)
  } catch (e) {
    categories.value = []
  }
  try {
    const res = await getProducts({ sortBy: 'sales', pageNum: 1, pageSize: 8 })
    hotProducts.value = res.list || []
  } catch (e) {
    hotProducts.value = []
  }
  try {
    if (user.isLoggedIn) {
      const rec = await getRecommendations({ scene: 'HOME', limit: 10 })
      const list = Array.isArray(rec) ? rec : rec.list || []
      recommendList.value = list.length ? list : (await getProducts({ sortBy: 'sales', pageNum: 1, pageSize: 10 })).list || []
    } else {
      const res = await getProducts({ sortBy: 'sales', pageNum: 1, pageSize: 10 })
      recommendList.value = res.list || []
    }
  } catch (e) {
    recommendList.value = []
  }
  try {
    const rp = await getRepurchaseReminders({ limit: 5 })
    repurchaseList.value = (Array.isArray(rp) ? rp : rp.list || []).filter((r) => r.due)
  } catch (e) {
    repurchaseList.value = []
  }
}

onMounted(loadData)
</script>

<style scoped>
.hero {
  background: linear-gradient(135deg, #2e9e5b, #46b56f);
  border-radius: 16px;
  padding: 40px 48px;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 24px;
}
.hero-text h1 {
  font-size: 30px;
  margin-bottom: 8px;
}
.hero-text p {
  font-size: 15px;
  opacity: 0.9;
}
.hero-search {
  display: flex;
  gap: 8px;
  width: 400px;
  max-width: 100%;
}
.search-input {
  flex: 1;
  padding: 12px 16px;
  border: none;
  border-radius: 8px;
  outline: none;
  font-size: 14px;
}
.section {
  margin-top: 36px;
}
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}
.section-title {
  font-size: 20px;
  font-weight: 700;
}
.section-more {
  color: var(--primary);
  font-size: 13px;
}
.recommend-hint {
  color: var(--text-light);
  font-size: 12px;
}
.category-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 14px;
}
.category-item {
  background: #fff;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  padding: 20px 10px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  transition: transform 0.2s;
}
.category-item:hover {
  transform: translateY(-3px);
  color: var(--primary);
}
.category-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: var(--primary-light);
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: 700;
}
.category-name {
  font-size: 14px;
  font-weight: 600;
}
.category-count {
  font-size: 12px;
  color: var(--text-light);
}
.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 18px;
}
.flash-entry {
  display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 16px;
  background: linear-gradient(135deg, #e07b39, #eaa04f); color: #fff;
  border-radius: 14px; padding: 24px 32px;
}
.flash-entry-text h2 { font-size: 20px; margin-bottom: 6px; }
.flash-entry-text p { font-size: 13px; opacity: 0.9; }
.repurchase-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 12px; }
.repurchase-item {
  display: flex; align-items: center; gap: 12px; background: #fff;
  border-radius: var(--radius); box-shadow: var(--shadow); padding: 10px 14px;
}
.repurchase-img { width: 56px; height: 56px; border-radius: 8px; overflow: hidden; flex: none; }
.repurchase-img img { width: 100%; height: 100%; object-fit: cover; }
.repurchase-info { flex: 1; min-width: 0; }
.repurchase-name { font-size: 14px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.repurchase-reason { font-size: 12px; color: #c0661f; margin-top: 3px; }
@media (max-width: 768px) {
  .hero {
    padding: 28px 20px;
  }
  .hero-text h1 {
    font-size: 24px;
  }
}
</style>
