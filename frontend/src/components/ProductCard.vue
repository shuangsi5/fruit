<template>
  <router-link :to="'/product/' + product.id" class="product-card">
    <div class="card-img">
      <img :src="imageUrl" :alt="product.name" @error="onImageError" />
      <span v-if="isFlashSale" class="img-tag flash">临期特卖 {{ discountPercent }}折</span>
      <span v-else-if="isLowStock" class="img-tag warning">库存紧张</span>
      <span v-else-if="isExpiring" class="img-tag danger">临期</span>
    </div>
    <div class="card-info">
      <div class="card-name">{{ product.name }}</div>
      <div class="card-subtitle">{{ product.subtitle || product.origin || '新鲜水果' }}</div>
      <div v-if="product.reason" class="card-reason">荐 · {{ product.reason }}</div>
      <div class="card-price">
        <span class="price" :class="{ 'price-sale': isFlashSale }">{{ formatMoney(displayPrice) }}</span>
        <span v-if="product.originalPrice" class="price-original">{{ formatMoney(product.originalPrice) }}</span>
        <span class="unit">/{{ product.unit || '斤' }}</span>
      </div>
      <div class="card-meta">
        <span>已售 {{ product.salesCount || 0 }}</span>
        <span>{{ product.merchantName || '官方优选' }}</span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney } from '../utils/format'

const props = defineProps({
  product: { type: Object, required: true }
})

const FALLBACK_IMAGE = '/img/fruits/orange.jpg'

const imageUrl = computed(() => props.product.mainImage || FALLBACK_IMAGE)

const onImageError = (event) => {
  if (event.target.src.endsWith(FALLBACK_IMAGE)) return
  event.target.src = FALLBACK_IMAGE
}

const isLowStock = computed(() => props.product.stock !== undefined && props.product.stock > 0 && props.product.stock < 10)
const isExpiring = computed(() => props.product.remainingDays !== undefined && props.product.remainingDays >= 0 && props.product.remainingDays <= 3)
const isFlashSale = computed(() => props.product.flashSalePrice != null)
const displayPrice = computed(() => isFlashSale.value ? props.product.flashSalePrice : props.product.price)
const discountPercent = computed(() => {
  if (!isFlashSale.value || !props.product.price) return 0
  return Math.round(props.product.flashSalePrice / props.product.price * 100)
})
</script>

<style scoped>
.product-card {
  display: block;
  background: #fff;
  border-radius: var(--radius);
  overflow: hidden;
  box-shadow: var(--shadow);
  transition: transform 0.2s, box-shadow 0.2s;
}
.product-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-lg);
}
.card-img {
  width: 100%;
  height: 180px;
  background: linear-gradient(135deg, #f0f7f1, #e3efe7);
  position: relative;
  overflow: hidden;
}
.card-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.img-tag {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 11px;
  color: #fff;
}
.img-tag.warning {
  background: var(--warning);
}
.img-tag.danger {
  background: var(--danger);
}
.img-tag.flash {
  background: #e07b39;
}
.card-info {
  padding: 14px;
}
.card-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card-subtitle {
  font-size: 12px;
  color: var(--text-light);
  margin: 4px 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card-reason {
  display: inline-block;
  font-size: 11px;
  color: var(--primary, #2e9e5b);
  background: var(--primary-light, #e8f5ee);
  border-radius: 6px;
  padding: 2px 8px;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
}
.card-price {
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.card-price .price {
  font-size: 18px;
}
.card-price .price-sale {
  color: #e07b39;
}
.unit {
  font-size: 12px;
  color: var(--text-light);
}
.card-meta {
  display: flex;
  justify-content: space-between;
  margin-top: 10px;
  font-size: 12px;
  color: var(--text-light);
}
</style>
