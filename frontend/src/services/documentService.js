import api from './api';

export const documentService = {
  upload: (file) => {
    const form = new FormData();
    form.append('file', file);
    return api.post('/documents/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  list: () => api.get('/documents'),
  get: (id) => api.get(`/documents/${id}`),
  delete: (id) => api.delete(`/documents/${id}`),
  status: (id) => api.get(`/documents/${id}/status`),
  getPage: (id, page) => api.get(`/documents/${id}/pages/${page}`),
};
