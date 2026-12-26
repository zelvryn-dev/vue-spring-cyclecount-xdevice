<script setup>
import { ref, watch } from 'vue';

const props = defineProps({
  item: { type: Object, default: null },
  photos: { type: Array, default: () => [] },
  busy: { type: Boolean, default: false },
});

const emit = defineEmits(['close', 'upload']);

const selectedFile = ref(null);
const damageNote = ref('');
const localError = ref('');

watch(
  () => props.item,
  () => {
    selectedFile.value = null;
    damageNote.value = '';
    localError.value = '';
  }
);

function onFileChange(event) {
  selectedFile.value = event.target.files?.[0] || null;
  localError.value = '';
}

function onSubmit() {
  if (!props.item || !selectedFile.value) {
    localError.value = 'Select a damage photo file first.';
    return;
  }
  emit('upload', {
    item: props.item,
    file: selectedFile.value,
    damageNote: damageNote.value,
  });
  selectedFile.value = null;
  damageNote.value = '';
}
</script>

<template>
  <div v-if="item" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Upload Damage Photo">
    <div class="modal-card">
      <h2>Damage Photo &middot; {{ item.binCode }}</h2>
      <p class="toolbar-subtitle">{{ item.skuCode }} - {{ item.skuName }}</p>
      <p v-if="localError" class="banner banner-error">{{ localError }}</p>

      <form @submit.prevent="onSubmit">
        <label class="form-field">
          <span>Photo File</span>
          <input
            type="file"
            accept="image/*"
            aria-label="Damage photo file"
            @change="onFileChange"
          />
        </label>

        <label class="form-field">
          <span>Damage Note</span>
          <input
            v-model="damageNote"
            type="text"
            placeholder="Describe carton or item damage..."
            aria-label="Damage note"
          />
        </label>

        <div class="modal-actions">
          <button type="button" class="btn" @click="emit('close')">Close</button>
          <button type="submit" class="btn btn-primary" :disabled="busy">Upload Photo</button>
        </div>
      </form>

      <ul v-if="photos.length" class="photo-list" aria-label="Uploaded damage photos">
        <li v-for="photo in photos" :key="photo.id">
          {{ photo.fileName }} ({{ photo.sizeBytes }} bytes) - {{ photo.damageNote || 'No note' }}
        </li>
      </ul>
    </div>
  </div>
</template>
