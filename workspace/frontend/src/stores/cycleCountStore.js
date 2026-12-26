import { defineStore } from 'pinia';
import {
  batchApproveCounts,
  fetchCounts,
  fetchItemPhotos,
  updateCount,
  uploadItemPhoto,
} from '../api/client';

export const useCycleCountStore = defineStore('cycleCount', {
  state: () => ({
    items: [],
    total: 0,
    summary: {
      totalBins: 0,
      totalSkus: 0,
      totalItems: 0,
      pendingCount: 0,
      countedCount: 0,
      approvedCount: 0,
    },
    filters: {
      zone: '',
      status: '',
      q: '',
    },
    loading: false,
    errorMessage: '',
    noticeMessage: '',
    selectedIds: [],
    activeIndex: 0,
    editingItem: null,
    photoItem: null,
    itemPhotos: [],
  }),

  actions: {
    async loadCounts() {
      this.loading = true;
      this.errorMessage = '';
      try {
        const res = await fetchCounts({
          zone: this.filters.zone,
          status: this.filters.status,
          q: this.filters.q,
          page: 0,
          size: 50,
        });
        this.items = res.items;
        this.total = res.total;
        this.summary = res.summary;
        if (this.activeIndex >= this.items.length) {
          this.activeIndex = Math.max(0, this.items.length - 1);
        }
      } catch (err) {
        this.errorMessage = err.message || 'Unable to load cycle counts';
      } finally {
        this.loading = false;
      }
    },

    toggleSelection(id) {
      if (this.selectedIds.includes(id)) {
        this.selectedIds = this.selectedIds.filter((itemId) => itemId !== id);
      } else {
        this.selectedIds = [...this.selectedIds, id];
      }
    },

    moveActive(delta) {
      if (!this.items.length) return;
      const next = Math.min(Math.max(0, this.activeIndex + delta), this.items.length - 1);
      this.activeIndex = next;
    },

    openEditorForActive() {
      if (this.items[this.activeIndex]) {
        this.editingItem = this.items[this.activeIndex];
      }
    },

    openEditor(item) {
      const idx = this.items.findIndex((entry) => entry.id === item.id);
      if (idx >= 0) this.activeIndex = idx;
      this.editingItem = item;
    },

    closeEditor() {
      this.editingItem = null;
    },

    async saveCount(item, countedQty, notes) {
      this.errorMessage = '';
      const updated = await updateCount(item.id, {
        countedQty: Number(countedQty),
        notes,
        operatorId: 'desktop-clerk',
      });
      this.replaceItem(updated);
      this.editingItem = null;
      this.noticeMessage = `Saved count ${updated.countedQty} for ${updated.binCode} (${updated.skuCode}).`;
      await this.loadCounts();
    },

    async approveSelected() {
      if (!this.selectedIds.length) return;
      this.errorMessage = '';
      try {
        const res = await batchApproveCounts(this.selectedIds);
        this.selectedIds = [];
        this.noticeMessage = `Approved ${res.updatedCount} item(s).`;
        await this.loadCounts();
      } catch (err) {
        this.errorMessage = err.message || 'Batch approval failed';
      }
    },

    async openPhotoModal(item) {
      this.photoItem = item;
      this.itemPhotos = [];
      try {
        this.itemPhotos = await fetchItemPhotos(item.id);
      } catch (err) {
        this.errorMessage = err.message || 'Failed to load damage photos';
      }
    },

    closePhotoModal() {
      this.photoItem = null;
      this.itemPhotos = [];
    },

    async submitPhoto(item, file, damageNote) {
      this.errorMessage = '';
      const created = await uploadItemPhoto(item.id, file, damageNote);
      this.itemPhotos = [created, ...this.itemPhotos];
      this.noticeMessage = `Uploaded damage photo ${created.fileName} for ${item.binCode}.`;
      await this.loadCounts();
      return created;
    },

    replaceItem(updated) {
      const idx = this.items.findIndex((entry) => entry.id === updated.id);
      if (idx >= 0) {
        this.items.splice(idx, 1, updated);
      }
    },
  },
});
