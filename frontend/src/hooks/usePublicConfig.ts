import { useQuery } from '@tanstack/react-query';
import { api } from '../services/api';

/** Runtime settings from the backend (demo vs real deployment, support contact). Cached for the session. */
export function usePublicConfig() {
  const q = useQuery({ queryKey: ['public-config'], queryFn: api.publicConfig, staleTime: Infinity, retry: 1 });
  return {
    demoMode: q.data?.demoMode ?? false,
    supportEmail: q.data?.supportEmail ?? '',
    assistantEnabled: q.data?.assistantEnabled ?? false,
    loaded: q.isSuccess,
  };
}
