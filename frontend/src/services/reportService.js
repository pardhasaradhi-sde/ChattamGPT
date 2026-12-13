import api from './api';

export const reportService = {
  generate: (conversationId) =>
    api.post(`/reports/${conversationId}`, {}, { responseType: 'blob' }),
  list: () => api.get('/reports'),
};
