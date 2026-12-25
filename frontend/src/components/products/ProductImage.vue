<script setup>
import { onBeforeUnmount, ref, watch } from 'vue'
import { Package } from 'lucide-vue-next'

import productService from '../../services/productService'

// Pictures need the login token, so they are loaded as files, not by URL
const props = defineProps({
  product: { type: Object, required: true },
  size: { type: Number, default: 42 },
})

const url = ref('')
let latestRequest = 0

function release() {
  if (url.value) URL.revokeObjectURL(url.value)
  url.value = ''
}

async function load() {
  const request = ++latestRequest
  release()

  if (!props.product.imageVersion) return

  try {
    const response = await productService.getImage(props.product.id)
    if (request === latestRequest) url.value = URL.createObjectURL(response.data)
  } catch {
    // The placeholder stays
  }
}

watch(() => [props.product.id, props.product.imageVersion], load, { immediate: true })

onBeforeUnmount(() => {
  latestRequest++
  release()
})
</script>

<template>
  <div class="product-image" :style="{ width: `${size}px`, height: `${size}px` }">
    <img v-if="url" :src="url" :alt="product.name" @error="release" />
    <Package v-else :size="Math.round(size * 0.42)" />
  </div>
</template>

<style scoped>
.product-image {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  overflow: hidden;
  max-width: 100%;
  border-radius: 9px;
  background: #eef2ff;
  color: #4f46e5;
}
img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: white;
}
</style>
