import { Navigate, useLocation } from 'react-router-dom';
import type { ReactNode } from 'react';
import { useAuth } from '../store/auth';
import type { Role } from '../types';
import EmptyState from '../components/common/EmptyState';

export default function RequireAuth({ children, roles }: { children: ReactNode; roles?: Role[] }) {
  const user = useAuth((s) => s.user);
  const location = useLocation();
  if (!user) return <Navigate to={`/login?next=${encodeURIComponent(location.pathname + location.search)}`} replace />;
  if (roles && !roles.some((r) => user.roles.includes(r)) && !user.roles.includes('ADMIN')) {
    return <EmptyState title="Not available for your account" description="This section needs a different role. Ask an administrator if you think this is a mistake." />;
  }
  return <>{children}</>;
}
