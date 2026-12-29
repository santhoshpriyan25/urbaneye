import axios, { AxiosError } from 'axios';
import type { ApiError } from '../types';

export const API_BASE = (import.meta.env.VITE_API_URL as string | undefined)?.replace(/\/$/, '') ?? '';
export const TOKEN_KEY = 'civicpulse_token';

export const api = axios.create({ baseURL: `${API_BASE}/api` });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (r) => r,
  (error: AxiosError) => {
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/')) {
      localStorage.removeItem(TOKEN_KEY);
      if (!window.location.pathname.startsWith('/login')) window.location.href = '/login?expired=1';
    }
    return Promise.reject(error);
  },
);

export function toApiError(e: unknown): ApiError {
  const ax = e as AxiosError<ApiError>;
  if (ax?.response?.data && typeof ax.response.data === 'object') {
    return { status: ax.response.status, message: ax.response.data.message ?? 'Request failed', fieldErrors: ax.response.data.fieldErrors };
  }
  if (ax?.request && !ax.response) return { status: 0, message: 'Cannot reach the server. Is the backend running on port 8080?' };
  return { status: 500, message: (e as Error)?.message ?? 'Unexpected error' };
}

export const fileUrl = (path: string | null | undefined) => (path ? `${API_BASE}${path}` : '');
