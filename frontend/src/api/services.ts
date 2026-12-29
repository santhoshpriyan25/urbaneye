import { api } from './client';
import type {
  AdminDashboard, AuthResponse, Category, CitizenDashboard, ComplaintDetail, ComplaintSummary,
  Department, DepartmentScore, DuplicateCandidate, DuplicateGroup, Impact, MaintenanceResult, NearbyComplaint,
  Page, Priority, PublicOverview, Status, User,
} from '../types';

export const authApi = {
  login: (email: string, password: string) => api.post<AuthResponse>('/auth/login', { email, password }).then((r) => r.data),
  register: (body: { fullName: string; email: string; password: string; phone?: string }) =>
    api.post<AuthResponse>('/auth/register', body).then((r) => r.data),
  me: () => api.get<User>('/auth/me').then((r) => r.data),
};

export const metaApi = {
  categories: () => api.get<Category[]>('/categories').then((r) => r.data),
  departments: () => api.get<Department[]>('/departments').then((r) => r.data),
};

export interface NewComplaint {
  title: string; description: string; categoryId: number; impactLevel: Impact;
  latitude: number; longitude: number; address?: string;
}

export const complaintApi = {
  create: (data: NewComplaint, images: File[]) => {
    const fd = new FormData();
    fd.append('data', new Blob([JSON.stringify(data)], { type: 'application/json' }));
    images.forEach((f) => fd.append('images', f));
    return api.post<ComplaintDetail>('/complaints', fd).then((r) => r.data);
  },
  mine: () => api.get<ComplaintSummary[]>('/complaints/mine').then((r) => r.data),
  dashboard: () => api.get<CitizenDashboard>('/complaints/dashboard').then((r) => r.data),
  get: (id: number) => api.get<ComplaintDetail>(`/complaints/${id}`).then((r) => r.data),
  confirm: (id: number, rating?: number, comment?: string) =>
    api.post<ComplaintDetail>(`/complaints/${id}/confirm`, { rating, comment }).then((r) => r.data),
  reopen: (id: number, reason: string) => api.post<ComplaintDetail>(`/complaints/${id}/reopen`, { reason }).then((r) => r.data),
  nearby: (lat: number, lng: number, categoryId?: number) =>
    api.get<NearbyComplaint[]>('/complaints/nearby', { params: { lat, lng, categoryId } }).then((r) => r.data),
  support: (id: number) => api.post<ComplaintDetail>(`/complaints/${id}/support`).then((r) => r.data),
  unsupport: (id: number) => api.delete<ComplaintDetail>(`/complaints/${id}/support`).then((r) => r.data),
  supported: () => api.get<ComplaintSummary[]>('/complaints/supported').then((r) => r.data),
};

export const publicApi = {
  overview: () => api.get<PublicOverview>('/public/overview').then((r) => r.data),
};

export interface ComplaintFilters { status?: Status | ''; categoryId?: number | ''; priority?: Priority | ''; departmentId?: number | ''; q?: string; overdue?: boolean | ''; page?: number; size?: number; sort?: string; }

const clean = (o: object) => Object.fromEntries(Object.entries(o).filter(([, v]) => v !== '' && v !== undefined && v !== null && v !== false));

export const adminApi = {
  dashboard: () => api.get<AdminDashboard>('/admin/dashboard').then((r) => r.data),
  list: (f: ComplaintFilters) => api.get<Page<ComplaintSummary>>('/admin/complaints', { params: clean(f) }).then((r) => r.data),
  get: (id: number) => api.get<ComplaintDetail>(`/admin/complaints/${id}`).then((r) => r.data),
  status: (id: number, status: Status, remark?: string) =>
    api.patch<ComplaintDetail>(`/admin/complaints/${id}/status`, { status, remark }).then((r) => r.data),
  assign: (id: number, departmentId: number, remark?: string) =>
    api.patch<ComplaintDetail>(`/admin/complaints/${id}/assign`, { departmentId, remark }).then((r) => r.data),
  priority: (id: number, priority: Priority, reason?: string) =>
    api.patch<ComplaintDetail>(`/admin/complaints/${id}/priority`, { priority, reason }).then((r) => r.data),
  resolve: (id: number, remark: string, images: File[]) => {
    const fd = new FormData();
    fd.append('remark', remark);
    images.forEach((f) => fd.append('images', f));
    return api.post<ComplaintDetail>(`/admin/complaints/${id}/resolve`, fd).then((r) => r.data);
  },
  duplicatesOf: (id: number) => api.get<DuplicateCandidate[]>(`/admin/complaints/${id}/duplicates`).then((r) => r.data),
  scorecard: () => api.get<DepartmentScore[]>('/admin/departments/scorecard').then((r) => r.data),
  updateSla: (categoryId: number, slaHours: number) =>
    api.patch<Category>(`/admin/categories/${categoryId}/sla`, { slaHours }).then((r) => r.data),
  runMaintenance: () => api.post<MaintenanceResult>('/admin/maintenance/run').then((r) => r.data),
  duplicateGroups: () => api.get<DuplicateGroup[]>('/admin/duplicates').then((r) => r.data),
  markDuplicate: (id: number, originalId: number) =>
    api.patch<ComplaintDetail>(`/admin/complaints/${id}/duplicate-of`, { originalId }).then((r) => r.data),
};
