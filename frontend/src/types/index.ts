export type Role = 'PET_OWNER' | 'DOCTOR' | 'ORG_MANAGER' | 'SELLER' | 'DISEASE_MANAGER' | 'ADMIN';
export type Id = string;

export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }

export interface User {
  id: Id; fullName: string; email: string; phone?: string; city?: string; state?: string; country?: string;
  photoUrl?: string; active: boolean; alertsOptIn: boolean; roles: Role[]; lastLoginAt?: string; createdAt: string;
}
export interface AuthResponse { accessToken: string; refreshToken: string; expiresInSeconds: number; user: User }

export interface Pet {
  id: Id; ownerId: Id; name: string; animalType: string; breed?: string; gender?: string; dateOfBirth?: string;
  weightKg?: number; colour?: string; photoUrl?: string; microchipNumber?: string; allergies?: string;
  existingConditions?: string; currentMedications?: string; createdAt: string;
}
export interface MedicalRecord {
  id: Id; petId: Id; recordType: string; title: string; description?: string; recordDate: string; doctorName?: string;
  attachmentUrl?: string; weightKg?: number; doctorId?: Id;
}
export interface PrescriptionItem { id: Id; medicineName: string; dosage?: string; frequency?: string; duration?: string; instructions?: string }
export interface Prescription {
  id: Id; petId: Id; doctorId: Id; doctorName: string; notes?: string; issuedDate: string; validUntil: string; items: PrescriptionItem[];
}
export interface Reminder { id: Id; petId: Id; title: string; reminderType: string; dueDate: string; notes?: string; status: string }
export interface TimelineEntry { kind: string; title: string; subtitle?: string; date: string; at?: string; status?: string; refId: Id }

export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'REJECTED' | 'SUSPENDED';
export type OrgType = 'HOSPITAL' | 'LABORATORY' | 'PHARMACY' | 'WELFARE_HUB' | 'SERVICE_PROVIDER';

export interface Doctor {
  id: Id; userId: Id; fullName: string; qualification?: string; registrationNumber?: string; specialization?: string;
  experienceYears: number; bio?: string; photoUrl?: string; hospitalId?: Id; city?: string; state?: string; phone?: string;
  email?: string; languages: string[]; consultationTypes: string[]; serviceAreas: string[]; clinicFee: number;
  homeVisitFee: number; onlineFee: number; slotMinutes: number; verificationStatus: VerificationStatus;
  verificationNotes?: string; rating: number; ratingCount: number;
}
export interface DoctorCard { doctor: Doctor; hospitalName?: string }
export interface AvailabilityRule { id?: Id; dayOfWeek: string; startTime: string; endTime: string; consultationType: string }
export interface BlockedDate { id: Id; blockedDate: string; reason?: string }
export interface Slot { start: string; end: string; consultationType: string; fee: number; label: string }

export interface Organization {
  id: Id; type: OrgType; name: string; description?: string; registrationNumber?: string; address?: string; city?: string;
  state?: string; phone?: string; email?: string; website?: string; openingHours?: string; facilities: string[];
  animalTypes: string[]; emergencyServices: boolean; homeService: boolean; onlineConsultation: boolean; photoUrl?: string;
  verificationStatus: VerificationStatus; verificationNotes?: string; rating: number; ratingCount: number; ownerId: Id;
}
export interface OrgService { id: Id; organizationId: Id; name: string; category: string; description?: string; price?: number; durationMinutes?: number }

export interface Appointment {
  id: Id; petId: Id; ownerId: Id; doctorId: Id; hospitalId?: Id; petName: string; ownerName: string; doctorName: string;
  consultationType: string; startTime: string; endTime: string; status: string; reason?: string; doctorNotes?: string;
  cancelReason?: string; fee: number; paymentStatus: string; reviewed: boolean;
}
export interface Review { id: Id; rating: number; comment?: string; authorName: string; createdAt: string }

export interface DiagnosticTest {
  id: Id; laboratoryId: Id; name: string; category: string; description?: string; sampleType?: string; price: number;
  homeCollection: boolean; turnaroundHours: number;
}
export interface LabBooking {
  id: Id; petId: Id; petName: string; ownerName: string; testName: string; laboratoryName: string; laboratoryId: Id;
  scheduledAt: string; homeCollection: boolean; address?: string; status: string; price: number; reportSummary?: string; reportUrl?: string;
}
export interface Medicine {
  id: Id; pharmacyId: Id; name: string; manufacturer?: string; category?: string; description?: string; price: number;
  stock: number; prescriptionRequired: boolean; batchNumber?: string; expiryDate?: string;
}
export interface MedicineView { medicine: Medicine; pharmacyName: string; pharmacyCity: string }
export interface MedicineOrder {
  id: Id; pharmacyId: Id; pharmacyName: string; ownerName: string; status: string; total: number; deliveryAddress: string;
  prescriptionId?: Id; createdAt: string; items: { id: Id; medicineName: string; quantity: number; unitPrice: number }[];
}
export interface Listing {
  id: Id; sellerId: Id; sellerName: string; title: string; description?: string; animalType: string; breed?: string;
  ageMonths?: number; gender?: string; city?: string; state?: string; healthInfo?: string; vaccinated: boolean; price?: number;
  photoUrl?: string; contactPhone?: string; status: string; moderationNotes?: string; reportCount: number; createdAt: string;
}
export interface AdoptionListing {
  id: Id; organizationId: Id; organizationName: string; kind: string; name: string; animalType: string; breed?: string;
  ageMonths?: number; gender?: string; healthStatus?: string; vaccinationDetails?: string; rescueBackground?: string;
  city?: string; requirements?: string; photoUrl?: string; status: string;
}
export interface AdoptionApplication {
  id: Id; listingId: Id; applicantName: string; listingName: string; organizationId: Id; message: string; homeType?: string;
  hasOtherPets: boolean; phone?: string; status: string; orgNotes?: string; createdAt: string;
}
export interface LostFoundPost {
  id: Id; userId: Id; userName: string; postType: string; animalType: string; petName?: string; description: string;
  lastSeenLocation?: string; city?: string; seenAt?: string; contactPhone?: string; status: string; createdAt: string;
}
export interface DiseaseReport {
  id: Id; reporterName: string; animalType: string; suspectedDisease?: string; symptoms: string; location?: string;
  city: string; state: string; affectedCount: number; dateObserved: string; status: string; reviewerNotes?: string; createdAt: string;
}
export interface DiseaseAlert {
  id: Id; reportId?: Id; title: string; diseaseName: string; species: string[]; symptoms?: string; transmission?: string;
  preventiveMeasures?: string; vaccinationInfo?: string; recommendedActions?: string; city?: string; state?: string;
  regionLabel?: string; status: string; severity: string; sources: string[]; published: boolean; publishedAt?: string; updatedAt: string;
}
export interface Community { id: Id; name: string; description?: string; category?: string; memberCount: number }
export interface CommunityPost {
  id: Id; communityId: Id; authorId: Id; authorName: string; content: string; educational: boolean; likeCount: number;
  commentCount: number; createdAt: string;
}
export interface PostView { post: CommunityPost; liked: boolean; communityName?: string }
export interface PostComment { id: Id; authorName: string; content: string; createdAt: string }
export interface Article { id: Id; title: string; category: string; summary?: string; body: string; authorName?: string; createdAt: string }
export interface AssistantItem { title: string; subtitle?: string | null; link: string; badge?: string | null }
export interface AssistantLink { label: string; to: string }
export interface AssistantReply { reply: string; items: AssistantItem[]; links: AssistantLink[]; suggestions: string[]; note?: string | null }
export interface AppNotification { id: Id; type: string; title: string; message?: string; link?: string; read: boolean; createdAt: string }
export interface AuditLog { id: Id; actorEmail?: string; action: string; entityType?: string; entityId?: string; details?: string; ip?: string; createdAt: string }
export interface DiseaseNews {
  id: Id; source: string; title: string; url: string; publisher?: string; publishedAt: string; disease: string;
  species: string[]; state: string; status: string; alertId?: Id; createdAt: string;
}
export interface NewsDesk {
  enabled: boolean; running: boolean; lastRunAt?: string; lastRunSummary: string; sources: string[]; items: DiseaseNews[];
}
