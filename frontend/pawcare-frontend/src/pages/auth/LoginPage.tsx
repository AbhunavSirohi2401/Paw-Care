import { Alert, Box, Button, Chip, Divider, Link as MuiLink, TextField, Typography } from '@mui/material';
import { zodResolver } from '@hookform/resolvers/zod';
import { useForm } from 'react-hook-form';
import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { z } from 'zod';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import AuthShell from './AuthShell';
import { usePublicConfig } from '../../hooks/usePublicConfig';

const schema = z.object({ email: z.string().email('Enter a valid email'), password: z.string().min(1, 'Password is required') });
type Form = z.infer<typeof schema>;

const DEMO = [
  { label: 'Pet Owner', email: 'owner@pawcare.demo' },
  { label: 'Doctor', email: 'doctor@pawcare.demo' },
  { label: 'Hospital', email: 'hospital@pawcare.demo' },
  { label: 'Laboratory', email: 'lab@pawcare.demo' },
  { label: 'Pharmacy', email: 'pharmacy@pawcare.demo' },
  { label: 'Rescue Shelter', email: 'shelter@pawcare.demo' },
  { label: 'Seller', email: 'seller@pawcare.demo' },
  { label: 'Alert Desk', email: 'alerts@pawcare.demo' },
  { label: 'Admin', email: 'admin@pawcare.demo' },
];

export default function LoginPage() {
  const showDemo = usePublicConfig().demoMode;
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const setSession = useAuth((s) => s.setSession);
  const [error, setError] = useState('');
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<Form>({ resolver: zodResolver(schema) });

  const doLogin = async (v: Form) => {
    setError('');
    try {
      setSession(await api.login(v));
      navigate(params.get('next') || '/dashboard', { replace: true });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Login failed');
    }
  };

  const reg = (name: keyof Form) => {
    const { ref, ...rest } = register(name);
    return { ...rest, inputRef: ref, error: !!errors[name], helperText: errors[name]?.message };
  };

  return (
    <AuthShell title="Welcome back" subtitle="Log in to manage your pets, appointments and more.">
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <Box component="form" onSubmit={handleSubmit(doLogin)} sx={{ display: 'grid', gap: 2 }}>
        <TextField label="Email" type="email" autoComplete="email" {...reg('email')} />
        <TextField label="Password" type="password" autoComplete="current-password" {...reg('password')} />
        <Button type="submit" variant="contained" size="large" disabled={isSubmitting}>{isSubmitting ? 'Logging in...' : 'Log in'}</Button>
      </Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', mt: 2 }}>
        <MuiLink component={Link} to="/forgot-password">Forgot password?</MuiLink>
        <MuiLink component={Link} to="/register">Create an account</MuiLink>
      </Box>
      {showDemo && (
        <>
          <Divider sx={{ my: 3 }}>Demo accounts</Divider>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>One click to explore each role (demo password PawCare@123).</Typography>
          <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>
            {DEMO.map((d) => (
              <Chip key={d.email} label={d.label} clickable color="primary" variant="outlined" disabled={isSubmitting}
                onClick={() => doLogin({ email: d.email, password: 'PawCare@123' })} />
            ))}
          </Box>
        </>
      )}
    </AuthShell>
  );
}
