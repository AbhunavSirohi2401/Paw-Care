import { http, qs } from './http';
import type * as T from '../types';

type Q = Record<string, string | number | boolean | undefined | null>;

export const api = {
  // auth & profile
  login: (b: { email: string; password: string }) => http.post<T.AuthResponse>('/auth/login', b),
  register: (b: unknown) => http.post<T.AuthResponse>('/auth/register', b),
  logout: (refreshToken: string) => http.post('/auth/logout', { refreshToken }),
  session: () => http.post<T.AuthResponse>('/auth/session'),
  forgot: (email: string) => http.post<{ message: string }>('/auth/forgot-password', { email }),
  reset: (token: string, newPassword: string) => http.post<{ message: string }>('/auth/reset-password', { token, newPassword }),
  me: () => http.get<T.User>('/users/me'),
  updateMe: (b: unknown) => http.put<T.User>('/users/me', b),
  changePassword: (b: unknown) => http.post<{ message: string }>('/users/me/password', b),
  deactivateMe: () => http.post<{ message: string }>('/users/me/deactivate'),

  // meta & stats
  publicStats: () => http.get<Record<string, number>>('/stats/public'),
  publicConfig: () => http.get<{ demoMode: boolean; supportEmail: string; assistantEnabled?: boolean }>('/meta/config'),
  assistantChat: (message: string) => http.post<T.AssistantReply>('/assistant/chat', { message }),

  // pets & health
  pets: () => http.get<T.Pet[]>('/pets'),
  pet: (id: string) => http.get<T.Pet>(`/pets/${id}`),
  createPet: (b: unknown) => http.post<T.Pet>('/pets', b),
  updatePet: (id: string, b: unknown) => http.put<T.Pet>(`/pets/${id}`, b),
  deletePet: (id: string) => http.del(`/pets/${id}`),
  records: (id: string) => http.get<T.MedicalRecord[]>(`/pets/${id}/medical-records`),
  addRecord: (id: string, b: unknown) => http.post<T.MedicalRecord>(`/pets/${id}/medical-records`, b),
  prescriptions: (id: string) => http.get<T.Prescription[]>(`/pets/${id}/prescriptions`),
  myPrescriptions: () => http.get<{ prescription: T.Prescription; petName: string; valid: boolean }[]>('/prescriptions/mine'),
  reminders: (id: string) => http.get<T.Reminder[]>(`/pets/${id}/reminders`),
  addReminder: (id: string, b: unknown) => http.post<T.Reminder>(`/pets/${id}/reminders`, b),
  setReminderStatus: (id: string, status: string) => http.put<T.Reminder>(`/reminders/${id}/status`, { status }),
  upcomingReminders: () => http.get<{ reminder: T.Reminder; petName: string }[]>('/reminders/upcoming'),
  timeline: (id: string) => http.get<T.TimelineEntry[]>(`/pets/${id}/timeline`),

  // doctors
  doctors: (q: Q) => http.get<T.Page<T.DoctorCard>>('/doctors' + qs(q)),
  doctor: (id: string) => http.get<T.DoctorCard>(`/doctors/${id}`),
  createDoctor: (b: unknown) => http.post<T.Doctor>('/doctors', b),
  updateMyDoctor: (b: unknown) => http.put<T.Doctor>('/doctors/me', b),
  availability: (id: string) => http.get<{ rules: T.AvailabilityRule[]; blockedDates: T.BlockedDate[] }>(`/doctors/${id}/availability`),
  setAvailability: (id: string, rules: T.AvailabilityRule[]) => http.post<T.AvailabilityRule[]>(`/doctors/${id}/availability`, { rules }),
  blockDate: (id: string, b: unknown) => http.post<T.BlockedDate>(`/doctors/${id}/blocked-dates`, b),
  unblockDate: (id: string, blockId: string) => http.del(`/doctors/${id}/blocked-dates/${blockId}`),
  doctorReviews: (id: string) => http.get<T.Review[]>(`/doctors/${id}/reviews`),

  // appointments
  slots: (doctorId: string, date: string, consultationType?: string) =>
    http.get<T.Slot[]>('/appointments/available-slots' + qs({ doctorId, date, consultationType })),
  book: (b: unknown) => http.post<T.Appointment>('/appointments', b),
  appointments: (scope?: string, organizationId?: string) => http.get<T.Appointment[]>('/appointments' + qs({ scope, organizationId })),
  apptAction: (id: string, action: string, b?: unknown) => http.put<T.Appointment>(`/appointments/${id}/${action}`, b),
  review: (id: string, b: unknown) => http.post(`/appointments/${id}/review`, b),

  // organizations
  orgs: (q: Q) => http.get<T.Page<T.Organization>>('/organizations' + qs(q)),
  org: (id: string) => http.get<T.Organization>(`/organizations/${id}`),
  myOrgs: () => http.get<T.Organization[]>('/organizations/mine'),
  createOrg: (b: unknown) => http.post<T.Organization>('/organizations', b),
  updateOrg: (id: string, b: unknown) => http.put<T.Organization>(`/organizations/${id}`, b),
  orgDoctors: (id: string) => http.get<T.DoctorCard[]>(`/organizations/${id}/doctors`),
  addOrgDoctor: (id: string, doctorEmail: string) => http.post(`/organizations/${id}/doctors`, { doctorEmail }),
  removeOrgDoctor: (id: string, doctorId: string) => http.del(`/organizations/${id}/doctors/${doctorId}`),
  orgServices: (id: string) => http.get<T.OrgService[]>(`/organizations/${id}/services`),
  addOrgService: (id: string, b: unknown) => http.post<T.OrgService>(`/organizations/${id}/services`, b),
  deleteOrgService: (id: string, sid: string) => http.del(`/organizations/${id}/services/${sid}`),
  orgMembers: (id: string) => http.get<{ id: string; name: string; email: string; memberRole: string }[]>(`/organizations/${id}/members`),
  addOrgMember: (id: string, email: string) => http.post(`/organizations/${id}/members`, { email }),
  providerServices: (q: Q) =>
    http.get<{ service: T.OrgService; providerName: string; city: string; phone: string }[]>('/meta/services' + qs(q)),

  // labs
  labTests: (labId: string) => http.get<T.DiagnosticTest[]>(`/laboratories/${labId}/tests`),
  addLabTest: (labId: string, b: unknown) => http.post<T.DiagnosticTest>(`/laboratories/${labId}/tests`, b),
  deleteLabTest: (labId: string, id: string) => http.del(`/laboratories/${labId}/tests/${id}`),
  bookLab: (b: unknown) => http.post<T.LabBooking>('/lab-bookings', b),
  labBookings: (scope?: string, laboratoryId?: string) => http.get<T.LabBooking[]>('/lab-bookings' + qs({ scope, laboratoryId })),
  labBookingStatus: (id: string, status: string) => http.put<T.LabBooking>(`/lab-bookings/${id}/status`, { status }),
  uploadLabReport: (b: unknown) => http.post<T.LabBooking>('/lab-reports', b),

  // pharmacy
  medicines: (q: Q) => http.get<T.MedicineView[]>('/medicines' + qs(q)),
  pharmacyInventory: (id: string) => http.get<T.Medicine[]>(`/pharmacies/${id}/medicines`),
  addMedicine: (id: string, b: unknown) => http.post<T.Medicine>(`/pharmacies/${id}/medicines`, b),
  updateMedicine: (id: string, mid: string, b: unknown) => http.put<T.Medicine>(`/pharmacies/${id}/medicines/${mid}`, b),
  deleteMedicine: (id: string, mid: string) => http.del(`/pharmacies/${id}/medicines/${mid}`),
  placeOrder: (b: unknown) => http.post<T.MedicineOrder>('/medicine-orders', b),
  orders: (scope?: string, pharmacyId?: string) => http.get<T.MedicineOrder[]>('/medicine-orders' + qs({ scope, pharmacyId })),
  orderStatus: (id: string, status: string) => http.put<T.MedicineOrder>(`/medicine-orders/${id}/status`, { status }),

  // marketplace
  listings: (q: Q) => http.get<{ listing: T.Listing; favorite: boolean }[]>('/marketplace/listings' + qs(q)),
  listing: (id: string) => http.get<T.Listing>(`/marketplace/listings/${id}`),
  myListings: () => http.get<T.Listing[]>('/marketplace/listings/mine'),
  createListing: (b: unknown) => http.post<T.Listing>('/marketplace/listings', b),
  updateListing: (id: string, b: unknown) => http.put<T.Listing>(`/marketplace/listings/${id}`, b),
  listingStatus: (id: string, status: string) => http.put<T.Listing>(`/marketplace/listings/${id}/status`, { status }),
  reportListing: (id: string, reason: string) => http.post<{ message: string }>(`/marketplace/listings/${id}/report`, { reason }),
  toggleFavorite: (id: string) => http.post<{ favorite: boolean }>(`/marketplace/listings/${id}/favorite`),
  favorites: () => http.get<T.Listing[]>('/marketplace/favorites'),

  // adoption & lost-found
  adoptionListings: (q: Q) => http.get<T.AdoptionListing[]>('/adoption/listings' + qs(q)),
  adoptionListing: (id: string) => http.get<T.AdoptionListing>(`/adoption/listings/${id}`),
  orgAdoptionListings: (orgId: string) => http.get<T.AdoptionListing[]>(`/organizations/${orgId}/adoption-listings`),
  createAdoptionListing: (b: unknown) => http.post<T.AdoptionListing>('/adoption/listings', b),
  adoptionListingStatus: (id: string, status: string) => http.put<T.AdoptionListing>(`/adoption/listings/${id}/status`, { status }),
  applyAdoption: (b: unknown) => http.post<T.AdoptionApplication>('/adoption/applications', b),
  applications: (organizationId?: string) => http.get<T.AdoptionApplication[]>('/adoption/applications' + qs({ organizationId })),
  updateApplication: (id: string, b: unknown) => http.put<T.AdoptionApplication>(`/adoption/applications/${id}`, b),
  lostFound: (q: Q) => http.get<T.LostFoundPost[]>('/lost-found' + qs(q)),
  createLostFound: (b: unknown) => http.post<{ post: T.LostFoundPost; possibleMatches: T.LostFoundPost[] }>('/lost-found', b),
  resolveLostFound: (id: string) => http.put(`/lost-found/${id}/resolve`),

  // disease
  alerts: (view = 'active', state?: string) => http.get<T.DiseaseAlert[]>('/disease-alerts' + qs({ view, state })),
  alert: (id: string) => http.get<T.DiseaseAlert>(`/disease-alerts/${id}`),
  allAlerts: () => http.get<T.DiseaseAlert[]>('/disease-alerts/manage/all'),
  createAlert: (b: unknown) => http.post<T.DiseaseAlert>('/disease-alerts', b),
  updateAlert: (id: string, b: unknown) => http.put<T.DiseaseAlert>(`/disease-alerts/${id}`, b),
  alertAction: (id: string, action: string, b?: unknown) => http.put<T.DiseaseAlert>(`/disease-alerts/${id}/${action}`, b),
  reportDisease: (b: unknown) => http.post<T.DiseaseReport>('/disease-reports', b),
  diseaseReports: (scope?: string) => http.get<T.DiseaseReport[]>('/disease-reports' + qs({ scope })),
  reviewReport: (id: string, b: unknown) => http.put<T.DiseaseReport>(`/disease-reports/${id}/review`, b),
  diseaseNews: (state?: string) => http.get<T.DiseaseNews[]>('/disease-news' + qs({ state })),
  newsDesk: () => http.get<T.NewsDesk>('/disease-news/manage'),
  refreshNews: () => http.post<{ started: boolean }>('/disease-news/refresh'),
  dismissNews: (id: string) => http.put<T.DiseaseNews>(`/disease-news/${id}/dismiss`),
  promoteNews: (id: string) => http.put<T.DiseaseAlert>(`/disease-news/${id}/promote`),

  // community
  communities: (q?: string) => http.get<{ community: T.Community; joined: boolean }[]>('/communities' + qs({ q })),
  community: (id: string) => http.get<{ community: T.Community; joined: boolean }>(`/communities/${id}`),
  createCommunity: (b: unknown) => http.post<T.Community>('/communities', b),
  joinCommunity: (id: string) => http.post<{ joined: boolean }>(`/communities/${id}/join`),
  communityPosts: (id: string) => http.get<T.PostView[]>(`/communities/${id}/posts`),
  feed: () => http.get<T.PostView[]>('/posts/feed'),
  createPost: (id: string, b: unknown) => http.post<T.CommunityPost>(`/communities/${id}/posts`, b),
  likePost: (id: string) => http.post<{ liked: boolean; likeCount: number }>(`/posts/${id}/like`),
  comments: (id: string) => http.get<T.PostComment[]>(`/posts/${id}/comments`),
  addComment: (id: string, content: string) => http.post<T.PostComment>(`/posts/${id}/comments`, { content }),
  reportPost: (id: string) => http.post<{ message: string }>(`/posts/${id}/report`),

  // knowledge, notifications
  articles: (category?: string) => http.get<T.Article[]>('/articles' + qs({ category })),
  article: (id: string) => http.get<T.Article>(`/articles/${id}`),
  createArticle: (b: unknown) => http.post<T.Article>('/articles', b),
  notifications: () => http.get<T.Page<T.AppNotification>>('/notifications?size=50'),
  unreadCount: () => http.get<{ count: number }>('/notifications/unread-count'),
  markRead: (id: string) => http.put(`/notifications/${id}/read`),
  markAllRead: () => http.put('/notifications/read-all'),

  // admin
  adminStats: () => http.get<Record<string, number>>('/admin/stats'),
  verifications: () => http.get<{ doctors: T.Doctor[]; organizations: T.Organization[] }>('/admin/verifications'),
  verifyDoctor: (id: string, b: unknown) => http.put(`/admin/doctors/${id}/verification`, b),
  verifyOrg: (id: string, b: unknown) => http.put(`/admin/organizations/${id}/verification`, b),
  adminUsers: (q?: string) => http.get<T.Page<T.User>>('/admin/users' + qs({ q })),
  setUserRoles: (id: string, roles: string[]) => http.put<T.User>(`/admin/users/${id}/roles`, { roles }),
  setUserActive: (id: string, active: boolean) => http.put<T.User>(`/admin/users/${id}/active`, { active }),
  moderationListings: (status: string) => http.get<{ listing: T.Listing; reports: { reason: string }[] }[]>('/admin/listings' + qs({ status })),
  moderateListing: (id: string, b: unknown) => http.put(`/admin/listings/${id}/moderate`, b),
  reportedPosts: () => http.get<T.CommunityPost[]>('/admin/posts/reported'),
  hidePost: (id: string, hidden: boolean) => http.put(`/admin/posts/${id}/hidden`, { hidden }),
  auditLogs: (page = 0) => http.get<T.Page<T.AuditLog>>(`/admin/audit-logs?page=${page}`),
};
