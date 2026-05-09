import axios from 'axios';

const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

// Attach JWT token to every request automatically
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

// Auto-logout on 401
api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token');
      localStorage.removeItem('currentUser');
      window.location.href = '/login';
    }
    return Promise.reject(err);
  }
);

// ── Auth ──────────────────────────────────────────
export const authAPI = {
  login:    (data) => api.post('/auth/login', data),
  register: (data) => api.post('/auth/register', data),
};

// ── Resumes ───────────────────────────────────────
export const resumeAPI = {
  upload:   (formData) => api.post('/resumes/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  }),
  analyze:  (id, targetRole) => api.post(`/resumes/${id}/analyze`, { targetRole }, {
    timeout: 0,
  }),
  getMyResumes: () => api.get('/resumes/my'),
  deleteResume: (id) => api.delete(`/resumes/${id}`),
};

// ── Admin ─────────────────────────────────────────
export const adminAPI = {
  getAllResumes: () => api.get('/resumes/admin/all'),
};

export default api;
