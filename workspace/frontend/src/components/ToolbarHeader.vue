<script setup>
defineProps({
  summary: { type: Object, required: true },
  filters: { type: Object, required: true },
  selectedCount: { type: Number, required: true },
});

const emit = defineEmits(['filter-change', 'batch-approve']);

function onZoneChange(event) {
  emit('filter-change', { zone: event.target.value });
}

function onStatusChange(event) {
  emit('filter-change', { status: event.target.value });
}

function onSearchInput(event) {
  emit('filter-change', { q: event.target.value });
}
</script>

<template>
  <header class="toolbar-header">
    <div class="toolbar-brand">
      <h1>Warehouse CycleCount Console</h1>
      <p class="toolbar-subtitle">Deterministic Bin &amp; SKU Inventory Reconciliation</p>
    </div>
    <div class="kpi-strip" aria-label="Warehouse summary">
      <span class="kpi-pill">Bins: <strong>{{ summary.totalBins }}</strong></span>
      <span class="kpi-pill">SKUs: <strong>{{ summary.totalSkus }}</strong></span>
      <span class="kpi-pill">Pending: <strong>{{ summary.pendingCount }}</strong></span>
      <span class="kpi-pill">Counted: <strong>{{ summary.countedCount }}</strong></span>
      <span class="kpi-pill">Approved: <strong>{{ summary.approvedCount }}</strong></span>
    </div>
  </header>

  <section class="filter-bar" aria-label="Filters and batch actions">
    <div class="filter-controls">
      <select aria-label="Filter by zone" :value="filters.zone" @change="onZoneChange">
        <option value="">All Zones</option>
        <option value="A">Zone A</option>
        <option value="B">Zone B</option>
        <option value="C">Zone C</option>
        <option value="D">Zone D</option>
      </select>

      <select aria-label="Filter by status" :value="filters.status" @change="onStatusChange">
        <option value="">All Statuses</option>
        <option value="PENDING">Pending</option>
        <option value="COUNTED">Counted</option>
        <option value="APPROVED">Approved</option>
      </select>

      <input
        type="search"
        aria-label="Search bin or SKU"
        placeholder="Search bin or SKU..."
        :value="filters.q"
        @input="onSearchInput"
      />

      <span class="shortcut-hint">Shortcuts: J/K navigate, Enter edit</span>
    </div>

    <button
      type="button"
      class="btn btn-primary"
      data-testid="batch-approve-btn"
      :disabled="selectedCount === 0"
      @click="emit('batch-approve')"
    >
      Approve Selected ({{ selectedCount }})
    </button>
  </section>
</template>
