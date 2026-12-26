<script setup>
import { ref, watch } from 'vue';

const props = defineProps({
  item: { type: Object, default: null },
  busy: { type: Boolean, default: false },
});

const emit = defineEmits(['close', 'save']);

const countedQty = ref(0);
const notes = ref('');

watch(
  () => props.item,
  (item) => {
    if (item) {
      countedQty.value = item.countedQty ?? item.expectedQty;
      notes.value = item.notes || '';
    }
  },
  { immediate: true }
);

function onSubmit() {
  if (!props.item) return;
  emit('save', {
    item: props.item,
    countedQty: Number(countedQty.value),
    notes: notes.value,
  });
}
</script>

<template>
  <div v-if="item" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Edit Cycle Count">
    <div class="modal-card">
      <h2>Count {{ item.binCode }} &middot; {{ item.skuCode }}</h2>
      <p class="toolbar-subtitle">{{ item.skuName }} (Expected: {{ item.expectedQty }} {{ item.uom }})</p>

      <form @submit.prevent="onSubmit">
        <label class="form-field">
          <span>Counted Quantity</span>
          <input
            v-model.number="countedQty"
            type="number"
            min="0"
            required
            aria-label="Counted Quantity"
          />
        </label>

        <label class="form-field">
          <span>Notes</span>
          <textarea
            v-model="notes"
            rows="3"
            maxlength="500"
            aria-label="Count Notes"
          />
        </label>

        <div class="modal-actions">
          <button type="button" class="btn" @click="emit('close')">Cancel</button>
          <button type="submit" class="btn btn-primary" :disabled="busy">Save Count</button>
        </div>
      </form>
    </div>
  </div>
</template>
