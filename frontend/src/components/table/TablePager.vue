<script setup>
defineProps({
  table: { type: Object, required: true },
})
</script>

<template>
  <div v-if="table.total > 10" class="pager">
    <span>
      {{ (table.page - 1) * table.pageSize + 1 }}–{{
        Math.min(table.page * table.pageSize, table.total)
      }}
      of {{ table.total }}
    </span>

    <label>
      Rows
      <select v-model.number="table.pageSize">
        <option :value="10">10</option>
        <option :value="25">25</option>
        <option :value="50">50</option>
      </select>
    </label>

    <button type="button" :disabled="table.page <= 1" @click="table.page--">Previous</button>
    <span>Page {{ table.page }} of {{ table.pageCount }}</span>
    <button type="button" :disabled="table.page >= table.pageCount" @click="table.page++">
      Next
    </button>
  </div>
</template>

<style scoped>
.pager {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding: 12px 16px;
  color: var(--text-secondary, #64748b);
  font-size: 12px;
}
select,
button {
  padding: 6px 10px;
  border: 1px solid var(--border, #e5e7eb);
  border-radius: 7px;
  background: var(--surface, white);
  color: var(--text-primary, #344054);
  font-size: 12px;
}
button {
  cursor: pointer;
}
button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
