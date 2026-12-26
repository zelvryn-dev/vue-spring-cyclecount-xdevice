<script setup>
import { onMounted, onUnmounted, ref } from 'vue';
import { useCycleCountStore } from '../stores/cycleCountStore';
import ToolbarHeader from '../components/ToolbarHeader.vue';
import DesktopCountTable from '../components/DesktopCountTable.vue';
import CountEditModal from '../components/CountEditModal.vue';
import PhotoUploadModal from '../components/PhotoUploadModal.vue';

const store = useCycleCountStore();
const saving = ref(false);
const uploading = ref(false);

function onFilterChange(patch) {
  Object.assign(store.filters, patch);
  store.loadCounts();
}

async function onSaveCount({ item, countedQty, notes }) {
  saving.value = true;
  try {
    await store.saveCount(item, countedQty, notes);
  } catch (err) {
    store.errorMessage = err?.message || 'Unable to save count';
  } finally {
    saving.value = false;
  }
}

async function onUploadPhoto({ item, file, damageNote }) {
  uploading.value = true;
  try {
    await store.submitPhoto(item, file, damageNote);
  } catch (err) {
    store.errorMessage = err?.message || 'Upload failed';
  } finally {
    uploading.value = false;
  }
}

function onKeyDown(event) {
  const tag = event.target?.tagName?.toUpperCase();
  if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') {
    if (event.key === 'Escape') {
      store.closeEditor();
      store.closePhotoModal();
    }
    return;
  }

  if (store.editingItem || store.photoItem) {
    if (event.key === 'Escape') {
      store.closeEditor();
      store.closePhotoModal();
    }
    return;
  }

  if (event.key === 'j' || event.key === 'J') {
    event.preventDefault();
    store.moveActive(1);
  } else if (event.key === 'k' || event.key === 'K') {
    event.preventDefault();
    store.moveActive(-1);
  } else if (event.key === 'Enter') {
    event.preventDefault();
    store.openEditorForActive();
  }
}

onMounted(() => {
  store.loadCounts();
  window.addEventListener('keydown', onKeyDown);
});

onUnmounted(() => {
  window.removeEventListener('keydown', onKeyDown);
});
</script>

<template>
  <main class="console-shell">
    <ToolbarHeader
      :summary="store.summary"
      :filters="store.filters"
      :selected-count="store.selectedIds.length"
      @filter-change="onFilterChange"
      @batch-approve="store.approveSelected"
    />

    <div v-if="store.noticeMessage" class="banner banner-info" role="status">
      {{ store.noticeMessage }}
    </div>
    <div v-if="store.errorMessage" class="banner banner-error" role="alert">
      {{ store.errorMessage }}
    </div>

    <DesktopCountTable
      :items="store.items"
      :selected-ids="store.selectedIds"
      :active-index="store.activeIndex"
      @toggle-select="store.toggleSelection"
      @select-active="(idx) => (store.activeIndex = idx)"
      @edit-item="store.openEditor"
      @open-photo="store.openPhotoModal"
    />

    <CountEditModal
      :item="store.editingItem"
      :busy="saving"
      @close="store.closeEditor"
      @save="onSaveCount"
    />

    <PhotoUploadModal
      :item="store.photoItem"
      :photos="store.itemPhotos"
      :busy="uploading"
      @close="store.closePhotoModal"
      @upload="onUploadPhoto"
    />
  </main>
</template>
