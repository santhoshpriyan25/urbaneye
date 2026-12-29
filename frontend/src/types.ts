export type Role = 'CITIZEN' | 'ADMIN';
export type Status = 'SUBMITTED' | 'UNDER_REVIEW' | 'ASSIGNED' | 'IN_PROGRESS' | 'RESOLVED' | 'REOPENED';
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type Impact = 'INDIVIDUAL' | 'STREET' | 'NEIGHBOURHOOD' | 'CITY_WIDE';

export const STATUSES: Status[] = ['SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'REOPENED'];
export const PRIORITIES: Priority[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

export interface User { id: number; fullName: string; email: string; phone?: string | null; role: Role; }
export interface AuthResponse { token: string; expiresInMs: number; user: User; }

export interface Category { id: number; code: string; name: string; severityWeight: number; description: string; defaultDepartmentId: number | null; slaMinutes: number; slaHours: number; }
export interface Department { id: number; name: string; description: string; contactEmail: string; }

export interface ComplaintSummary {
  id: number; complaintCode: string; title: string; categoryName: string; categoryCode: string;
  status: Status; priority: Priority; priorityScore: number; latitude: number; longitude: number;
  address: string | null; departmentName: string | null; reporterName: string; thumbnailUrl: string | null;
  createdAt: string; updatedAt: string;
  dueAt: string | null; overdue: boolean; supportCount: number; autoClosed: boolean;
}

export interface ImageInfo { id: number; url: string; imageType: 'ISSUE' | 'RESOLUTION'; contentType: string; sizeBytes: number; uploadedAt: string; }
export interface HistoryItem { id: number; fromStatus: Status | null; toStatus: Status; remark: string | null; updatedBy: string; updatedByRole: Role; createdAt: string; }
export interface Feedback { id: number; confirmed: boolean; rating: number | null; comment: string | null; user: string; createdAt: string; }

export interface ComplaintDetail {
  id: number; complaintCode: string; title: string; description: string;
  categoryId: number; categoryName: string; categoryCode: string;
  status: Status; allowedNextStatuses: Status[];
  priority: Priority; priorityScore: number; priorityReason: string | null; impactLevel: Impact;
  latitude: number; longitude: number; address: string | null;
  departmentId: number | null; departmentName: string | null;
  reporterId: number; reporterName: string; reporterEmail: string | null;
  citizenVerified: boolean | null; duplicateOfCode: string | null;
  createdAt: string; updatedAt: string; resolvedAt: string | null;
  dueAt: string | null; overdue: boolean; slaBreached: boolean; slaHours: number;
  autoClosed: boolean; supportCount: number; supportedByMe: boolean;
  images: ImageInfo[]; history: HistoryItem[]; feedback: Feedback[];
}

export interface DuplicateCandidate { id: number; complaintCode: string; title: string; status: Status; distanceMeters: number; hoursApart: number; createdAt: string; }
export interface DuplicateGroup { complaint: ComplaintSummary; candidates: DuplicateCandidate[]; }

export interface Page<T> { content: T[]; totalElements: number; totalPages: number; number: number; size: number; }

export interface CitizenDashboard { total: number; pending: number; resolved: number; reopened: number; byStatus: Record<Status, number>; recent: ComplaintSummary[]; supported: ComplaintSummary[]; }
export interface MapPoint { id: number; complaintCode: string; title: string; latitude: number; longitude: number; status: Status; priority: Priority; categoryName: string; overdue: boolean; }
export interface AdminDashboard {
  total: number; pending: number; resolved: number; highPriority: number; critical: number; unassigned: number; avgResolutionHours: number;
  overdue: number; autoClosed: number; verifiedRate: number | null; slaCompliance: number | null;
  byStatus: Record<string, number>; byCategory: Record<string, number>; byPriority: Record<string, number>; byDepartment: Record<string, number>;
  last14Days: { date: string; reported: number; resolved: number }[];
  recent: ComplaintSummary[]; mapPoints: MapPoint[];
}

export interface ApiError { status: number; message: string; fieldErrors?: Record<string, string> | null; }

export interface NearbyComplaint { id: number; complaintCode: string; title: string; status: Status; distanceMeters: number; supportCount: number; createdAt: string; mine: boolean; supportedByMe: boolean; }
export interface MaintenanceResult { backfilled: number; newlyOverdue: number; autoClosed: number; rescored: number; ranAt: string; }

export interface DepartmentScore {
  id: number; name: string; assigned: number; open: number; resolved: number; overdueOpen: number;
  slaCompliance: number | null; avgResolutionHours: number | null; reopenRate: number | null;
  avgRating: number | null; verifiedRate: number | null; score: number | null; grade: string;
}

export interface PublicPoint { complaintCode: string; title: string; categoryName: string; status: Status; priority: Priority; latitude: number; longitude: number; createdAt: string; supportCount: number; overdue: boolean; }
export interface PublicDepartment { name: string; score: number | null; grade: string; resolved: number; slaCompliance: number | null; avgRating: number | null; }
export interface PublicOverview {
  total: number; open: number; resolved: number; overdue: number;
  verifiedRate: number | null; slaCompliance: number | null; avgResolutionHours: number;
  byCategory: Record<string, number>; points: PublicPoint[]; departments: PublicDepartment[]; generatedAt: string;
}
