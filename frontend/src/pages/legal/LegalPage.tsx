import { Box, Card, CardContent, Typography } from '@mui/material';
import type { ReactNode } from 'react';
import { usePublicConfig } from '../../hooks/usePublicConfig';

export function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <Box sx={{ mb: 2.5 }}>
      <Typography variant="h6" sx={{ mb: 0.5 }}>{title}</Typography>
      <Typography component="div" color="text.secondary" sx={{ '& li': { mb: 0.5 } }}>{children}</Typography>
    </Box>
  );
}

export function Contact() {
  const { supportEmail } = usePublicConfig();
  return supportEmail ? <a href={`mailto:${supportEmail}`}>{supportEmail}</a> : <>the support contact shown by the operator of this service</>;
}

export default function LegalPage({ title, updated, children }: { title: string; updated: string; children: ReactNode }) {
  return (
    <Box sx={{ maxWidth: 820, mx: 'auto' }}>
      <Typography variant="h4" fontWeight={700}>{title}</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Last updated {updated}</Typography>
      <Card><CardContent>{children}</CardContent></Card>
    </Box>
  );
}
