<script setup>
defineProps({
  items: { type: Array, required: true },
  selectedIds: { type: Array, required: true },
  activeIndex: { type: Number, required: true },
});

const emit = defineEmits(['toggle-select', 'select-active', 'edit-item', 'open-photo']);

function formatVariance(item) {
  if (item.varianceQty === null || item.varianceQty === undefined) return '-';
  return item.varianceQty > 0 ? `+${item.varianceQty}` : String(item.varianceQty);
}
</script>

<template>
  <div class="table-panel">
    <table class="count-table" aria-label="Warehouse cycle counts table">
      <thead>
        <tr>
          <th>Sel</th>
          <th>Bin</th>
          <th>Zone / Aisle</th>
          <th>SKU</th>
          <th>Description</th>
          <th>Expected</th>
          <th>Counted</th>
          <th>Variance</th>
          <th>Status</th>
          <th>Photos</th>
          <th>Actions</th>
        </tr>
      </thead>
      <tbody>
        <tr
          v-for="(item, idx) in items"
          :key="item.id"
          :class="{ 'row-active': idx === activeIndex }"
          :data-active="idx === activeIndex ? 'true' : 'false'"
          :data-item-id="item.id"
          :data-bin-code="item.binCode"
          @click="emit('select-active', idx)"
        >
          <td>
            <input
              type="checkbox"
              :aria-label="`Select ${item.binCode} ${item.skuCode}`"
              :checked="selectedIds.includes(item.id)"
              @click.stop
              @change="emit('toggle-select', item.id)"
            />
          </td>
          <td><strong>{{ item.binCode }}</strong></td>
          <td>{{ item.zone }}-{{ item.aisle }} / {{ item.rack }}-{{ item.level }}</td>
          <td>{{ item.skuCode }}</td>
          <td>{{ item.skuName }}</td>
          <td>{{ item.expectedQty }} {{ item.uom }}</td>
          <td>{{ item.countedQty === null ? '-' : item.countedQty }}</td>
          <td>{{ formatVariance(item) }}</td>
          <td>
            <span class="status-badge" :class="`status-${item.status}`">{{ item.status }}</span>
          </td>
          <td>{{ item.photoCount }}</td>
          <td>
            <div class="hover-actions">
              <button
                type="button"
                class="row-action-btn"
                title="Edit Count"
                :aria-label="`Edit count ${item.binCode}`"
                @click.stop="emit('edit-item', item)"
              >
                Ed
              </button>
              <button
                type="button"
                class="row-action-btn"
                title="Upload Damage Photo"
                :aria-label="`Photo ${item.binCode}`"
                @click.stop="emit('open-photo', item)"
              >
                Ph
              </button>
            </div>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
