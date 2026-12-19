import { lazy, Suspense } from 'react';
import { Route, Routes } from 'react-router-dom';
import AppLayout from './components/layout/AppLayout';
import { PageLoader } from './components/common/Loading';
import RequireAuth from './routes/RequireAuth';

const HomePage = lazy(() => import('./pages/home/HomePage'));
const LoginPage = lazy(() => import('./pages/auth/LoginPage'));
const RegisterPage = lazy(() => import('./pages/auth/RegisterPage'));
const ForgotPasswordPage = lazy(() => import('./pages/auth/ForgotPasswordPage'));
const ResetPasswordPage = lazy(() => import('./pages/auth/ResetPasswordPage'));
const DashboardPage = lazy(() => import('./pages/dashboard/DashboardPage'));
const PetsPage = lazy(() => import('./pages/pets/PetsPage'));
const PetDetailPage = lazy(() => import('./pages/pets/PetDetailPage'));
const DoctorsPage = lazy(() => import('./pages/doctors/DoctorsPage'));
const DoctorDetailPage = lazy(() => import('./pages/doctors/DoctorDetailPage'));
const HospitalsPage = lazy(() => import('./pages/hospitals/HospitalsPage'));
const OrganizationDetailPage = lazy(() => import('./pages/hospitals/OrganizationDetailPage'));
const AppointmentsPage = lazy(() => import('./pages/appointments/AppointmentsPage'));
const DoctorAppointmentsPage = lazy(() => import('./pages/doctor/DoctorAppointmentsPage'));
const DoctorProfilePage = lazy(() => import('./pages/doctor/DoctorProfilePage'));
const LabsPage = lazy(() => import('./pages/laboratories/LabsPage'));
const LabBookingsPage = lazy(() => import('./pages/laboratories/LabBookingsPage'));
const PharmacyPage = lazy(() => import('./pages/pharmacy/PharmacyPage'));
const OrdersPage = lazy(() => import('./pages/pharmacy/OrdersPage'));
const ServicesPage = lazy(() => import('./pages/grooming/ServicesPage'));
const AdoptionPage = lazy(() => import('./pages/adoption/AdoptionPage'));
const MyApplicationsPage = lazy(() => import('./pages/adoption/MyApplicationsPage'));
const LostFoundPage = lazy(() => import('./pages/lost-found/LostFoundPage'));
const MarketplacePage = lazy(() => import('./pages/marketplace/MarketplacePage'));
const MyListingsPage = lazy(() => import('./pages/marketplace/MyListingsPage'));
const CommunityPage = lazy(() => import('./pages/community/CommunityPage'));
const CommunityDetailPage = lazy(() => import('./pages/community/CommunityDetailPage'));
const AlertsPage = lazy(() => import('./pages/disease-alerts/AlertsPage'));
const AlertDetailPage = lazy(() => import('./pages/disease-alerts/AlertDetailPage'));
const AlertDeskPage = lazy(() => import('./pages/disease-alerts/AlertDeskPage'));
const KnowledgePage = lazy(() => import('./pages/knowledge/KnowledgePage'));
const NotificationsPage = lazy(() => import('./pages/notifications/NotificationsPage'));
const MyOrganizationPage = lazy(() => import('./pages/organization/MyOrganizationPage'));
const AdminPage = lazy(() => import('./pages/admin/AdminPage'));
const ProfilePage = lazy(() => import('./pages/profile/ProfilePage'));
const NotFoundPage = lazy(() => import('./pages/NotFoundPage'));
const TermsPage = lazy(() => import('./pages/legal/TermsPage'));
const PrivacyPage = lazy(() => import('./pages/legal/PrivacyPage'));

const auth = (el: React.ReactNode, roles?: Parameters<typeof RequireAuth>[0]['roles']) => <RequireAuth roles={roles}>{el}</RequireAuth>;

export default function App() {
  return (
    <Suspense fallback={<PageLoader />}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/reset-password" element={<ResetPasswordPage />} />
        <Route element={<AppLayout />}>
          <Route index element={<HomePage />} />
          <Route path="dashboard" element={auth(<DashboardPage />)} />
          <Route path="pets" element={auth(<PetsPage />)} />
          <Route path="pets/:id" element={auth(<PetDetailPage />)} />
          <Route path="doctors" element={<DoctorsPage />} />
          <Route path="doctors/:id" element={<DoctorDetailPage />} />
          <Route path="hospitals" element={<HospitalsPage />} />
          <Route path="organizations/:id" element={<OrganizationDetailPage />} />
          <Route path="appointments" element={auth(<AppointmentsPage />)} />
          <Route path="doctor/appointments" element={auth(<DoctorAppointmentsPage />, ['DOCTOR'])} />
          <Route path="doctor/profile" element={auth(<DoctorProfilePage />, ['DOCTOR'])} />
          <Route path="labs" element={<LabsPage />} />
          <Route path="labs/bookings" element={auth(<LabBookingsPage />)} />
          <Route path="pharmacy" element={<PharmacyPage />} />
          <Route path="pharmacy/orders" element={auth(<OrdersPage />)} />
          <Route path="services" element={<ServicesPage />} />
          <Route path="adoption" element={<AdoptionPage />} />
          <Route path="adoption/applications" element={auth(<MyApplicationsPage />)} />
          <Route path="lost-found" element={<LostFoundPage />} />
          <Route path="marketplace" element={<MarketplacePage />} />
          <Route path="marketplace/mine" element={auth(<MyListingsPage />, ['SELLER'])} />
          <Route path="community" element={<CommunityPage />} />
          <Route path="community/:id" element={<CommunityDetailPage />} />
          <Route path="disease-alerts" element={<AlertsPage />} />
          <Route path="disease-alerts/manage" element={auth(<AlertDeskPage />, ['DISEASE_MANAGER'])} />
          <Route path="disease-alerts/:id" element={<AlertDetailPage />} />
          <Route path="knowledge" element={<KnowledgePage />} />
          <Route path="notifications" element={auth(<NotificationsPage />)} />
          <Route path="organization" element={auth(<MyOrganizationPage />, ['ORG_MANAGER'])} />
          <Route path="admin" element={auth(<AdminPage />, ['ADMIN'])} />
          <Route path="profile" element={auth(<ProfilePage />)} />
          <Route path="terms" element={<TermsPage />} />
          <Route path="privacy" element={<PrivacyPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Routes>
    </Suspense>
  );
}
