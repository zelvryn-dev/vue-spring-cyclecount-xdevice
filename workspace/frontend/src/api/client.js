const API_BASE = '/api';

async function parseJsonSafe(response) {
  const text = await response.text();
  if (!text) {
    return null;
  }
  try {
    return JSON.parse(text);
  } catch {
    return { message: text };
  }
}

export async function fetchCounts({ zone = '', status = '', q = '', page = 0, size = 50 } = {}) {
  const params = new URLSearchParams();
  if (zone) params.set('zone', zone);
  if (status) params.set('status', status);
  if (q) params.set('q', q);
  params.set('page', String(page));
  params.set('size', String(size));

  const response = await fetch(`${API_BASE}/counts?${params.toString()}`);
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || `Failed to load counts (${response.status})`);
  }
  return data;
}

export async function updateCount(id, payload) {
  const response = await fetch(`${API_BASE}/counts/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    const err = new Error(data?.message || `Failed to update count (${response.status})`);
    err.status = response.status;
    err.payload = data;
    throw err;
  }
  return data;
}

export async function batchApproveCounts(itemIds, approverId = 'supervisor-01') {
  const response = await fetch(`${API_BASE}/counts/batch-approve`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ itemIds, approverId }),
  });
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || `Failed to batch approve (${response.status})`);
  }
  return data;
}

export async function fetchItemPhotos(id) {
  const response = await fetch(`${API_BASE}/counts/${id}/photos`);
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || `Failed to fetch photos (${response.status})`);
  }
  return data;
}

export async function uploadItemPhoto(id, file, damageNote = '', uploadedBy = 'warehouse-operator') {
  const form = new FormData();
  form.append('file', file);
  form.append('damageNote', damageNote);
  form.append('uploadedBy', uploadedBy);

  const response = await fetch(`${API_BASE}/counts/${id}/photos`, {
    method: 'POST',
    body: form,
  });
  const data = await parseJsonSafe(response);
  if (!response.ok) {
    throw new Error(data?.message || `Failed to upload photo (${response.status})`);
  }
  return data;
}
