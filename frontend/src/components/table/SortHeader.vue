<script setup>
import { ArrowDown, ArrowUp, ArrowUpDown } from 'lucide-vue-next'

defineProps({
  table: { type: Object, required: true },
  column: { type: String, required: true },
})
</script>

<template>
  <th :aria-sort="table.sortKey !== column ? 'none' : table.ascending ? 'ascending' : 'descending'">
    <button type="button" class="sort-button" @click="table.sort(column)">
      <slot />
      <ArrowUpDown v-if="table.sortKey !== column" class="idle" :size="12" />
      <ArrowUp v-else-if="table.ascending" :size="12" />
      <ArrowDown v-else :size="12" />
    </button>
  </th>
</template>

<style scoped>
.sort-button {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  font: inherit;
  letter-spacing: inherit;
  text-transform: inherit;
  cursor: pointer;
}
.idle {
  opacity: 0.45;
}
</style>
