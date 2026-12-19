import { Chip } from '@mui/material';
import { label } from '../../utils/format';

type Color = 'default' | 'success' | 'warning' | 'error' | 'info' | 'primary' | 'secondary';
const MAP: Record<string, Color> = {
  VERIFIED: 'success', CONFIRMED: 'success', COMPLETED: 'success', APPROVED: 'success', DELIVERED: 'success', AVAILABLE: 'success',
  DONE: 'success', VALID: 'success', ADOPTED: 'success', SOLD: 'success', REHOMED: 'success', RESOLVED: 'success', OPEN: 'info',
  PENDING: 'warning', PENDING_APPROVAL: 'warning', SUBMITTED: 'warning', UNDER_REVIEW: 'warning', BOOKED: 'info', PLACED: 'info',
  RESERVED: 'info', RESCHEDULED: 'info', SAMPLE_COLLECTED: 'info', PACKED: 'info', OUT_FOR_DELIVERY: 'info',
  INTERVIEW_SCHEDULED: 'info', DRAFT: 'default', SUSPECTED: 'warning',
  REJECTED: 'error', CANCELLED: 'error', SUSPENDED: 'error', NO_SHOW: 'error', EXPIRED: 'error', WITHDRAWN: 'default',
  DISMISSED: 'default', HIGH: 'error', MEDIUM: 'warning', LOW: 'info', LOST: 'error', FOUND: 'success',
};

export default function StatusChip({ status, size = 'small' }: { status?: string; size?: 'small' | 'medium' }) {
  if (!status) return null;
  return <Chip size={size} color={MAP[status] ?? 'default'} label={label(status)} variant={MAP[status] ? 'filled' : 'outlined'} />;
}
