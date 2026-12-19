import { Avatar, Box, Card, CardContent, Typography } from '@mui/material';
import Pets from '@mui/icons-material/Pets';
import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';

export default function AuthShell({ title, subtitle, children, wide }: { title: string; subtitle?: string; children: ReactNode; wide?: boolean }) {
  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', p: 2,
      background: 'linear-gradient(135deg, #ccfbf1 0%, #f6f8fb 45%, #e0e7ff 100%)' }}>
      <Card sx={{ width: '100%', maxWidth: wide ? 640 : 440, borderRadius: 4, boxShadow: '0 20px 50px rgba(15,23,42,0.08)' }}>
        <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
          <Box component={Link} to="/" sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 3, textDecoration: 'none', color: 'inherit' }}>
            <Avatar sx={{ bgcolor: 'primary.main' }}><Pets /></Avatar>
            <Typography variant="h6" color="primary.dark" fontWeight={800}>PawCare</Typography>
          </Box>
          <Typography variant="h5">{title}</Typography>
          {subtitle && <Typography color="text.secondary" sx={{ mt: 0.5, mb: 3 }}>{subtitle}</Typography>}
          {children}
        </CardContent>
      </Card>
    </Box>
  );
}
