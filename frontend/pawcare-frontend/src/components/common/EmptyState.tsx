import { Box, Typography } from '@mui/material';
import InboxOutlined from '@mui/icons-material/InboxOutlined';
import type { ReactNode } from 'react';

export default function EmptyState({ title, description, action, icon }: { title: string; description?: string; action?: ReactNode; icon?: ReactNode }) {
  return (
    <Box sx={{ textAlign: 'center', py: 6, px: 2, color: 'text.secondary', border: '1px dashed #cbd5e1', borderRadius: 3, bgcolor: '#fff' }}>
      <Box sx={{ fontSize: 44, color: '#94a3b8', mb: 1 }}>{icon ?? <InboxOutlined fontSize="inherit" />}</Box>
      <Typography variant="h6" color="text.primary">{title}</Typography>
      {description && <Typography sx={{ mt: 0.5, maxWidth: 480, mx: 'auto' }}>{description}</Typography>}
      {action && <Box sx={{ mt: 2 }}>{action}</Box>}
    </Box>
  );
}
