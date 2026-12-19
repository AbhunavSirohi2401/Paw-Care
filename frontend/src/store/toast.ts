import { create } from 'zustand';

type Severity = 'success' | 'error' | 'info' | 'warning';
interface ToastState {
  open: boolean;
  message: string;
  severity: Severity;
  show: (message: string, severity?: Severity) => void;
  close: () => void;
}
export const useToast = create<ToastState>((set) => ({
  open: false,
  message: '',
  severity: 'success',
  show: (message, severity = 'success') => set({ open: true, message, severity }),
  close: () => set({ open: false }),
}));
export const toast = {
  success: (m: string) => useToast.getState().show(m, 'success'),
  error: (e: unknown) => useToast.getState().show(e instanceof Error ? e.message : String(e), 'error'),
  info: (m: string) => useToast.getState().show(m, 'info'),
};
