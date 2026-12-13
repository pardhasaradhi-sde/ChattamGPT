import api from './api';

export const legalService = {
  query: (data) => api.post('/legal/query', data),
  conversations: () => api.get('/legal/conversations'),
  conversation: (id) => api.get(`/legal/conversations/${id}`),
  deleteConversation: (id) => api.delete(`/legal/conversations/${id}`),
  submitFeedback: (data) => api.post('/feedback', data),
};
