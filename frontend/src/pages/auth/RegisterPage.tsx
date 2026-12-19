import { Alert, Box, Button, Link as MuiLink, MenuItem, TextField, Typography } from '@mui/material';
import { zodResolver } from '@hookform/resolvers/zod';
import { useForm } from 'react-hook-form';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { api } from '../../services/api';
import { ApiError } from '../../services/http';
import { useAuth } from '../../store/auth';
import AuthShell from './AuthShell';

const schema = z.object({
  fullName: z.string().min(2, 'Enter your name').max(120),
  email: z.string().email('Enter a valid email'),
  phone: z.string().max(30).optional(),
  password: z.string().regex(/^(?=.*[A-Za-z])(?=.*\d).{8,72}$/, 'At least 8 characters with letters and numbers'),
  city: z.string().min(2, 'City is required').max(80),
  state: z.string().max(80).optional(),
  intendedRole: z.enum(['PET_OWNER', 'DOCTOR', 'ORG_MANAGER', 'SELLER']),
});
type Form = z.infer<typeof schema>;

const ROLES = [
  { value: 'PET_OWNER', label: 'Pet owner / adopter', next: '/pets' },
  { value: 'DOCTOR', label: 'Veterinary doctor', next: '/doctor/profile' },
  { value: 'ORG_MANAGER', label: 'Hospital, lab, pharmacy, shelter or service provider', next: '/organization' },
  { value: 'SELLER', label: 'Pet seller / breeder', next: '/marketplace/mine' },
];

export default function RegisterPage() {
  const navigate = useNavigate();
  const setSession = useAuth((s) => s.setSession);
  const [error, setError] = useState('');
  const { register, handleSubmit, setError: setFieldError, formState: { errors, isSubmitting } } = useForm<Form>({
    resolver: zodResolver(schema), defaultValues: { intendedRole: 'PET_OWNER' },
  });
  const reg = (name: keyof Form) => {
    const { ref, ...rest } = register(name);
    return { ...rest, inputRef: ref, error: !!errors[name], helperText: errors[name]?.message };
  };

  const onSubmit = async (v: Form) => {
    setError('');
    try {
      setSession(await api.register({ ...v, country: 'India' }));
      navigate(ROLES.find((r) => r.value === v.intendedRole)?.next ?? '/dashboard', { replace: true });
    } catch (e) {
      if (e instanceof ApiError && e.fieldErrors) Object.entries(e.fieldErrors).forEach(([k, m]) => setFieldError(k as keyof Form, { message: m }));
      setError(e instanceof Error ? e.message : 'Registration failed');
    }
  };

  return (
    <AuthShell wide title="Create your PawCare account" subtitle="One account for pet care, adoption and community. You can hold several roles.">
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <Box component="form" onSubmit={handleSubmit(onSubmit)} sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
        <TextField label="Full name" {...reg('fullName')} />
        <TextField label="Email" type="email" {...reg('email')} />
        <TextField label="Mobile number" type="tel" {...reg('phone')} />
        <TextField label="Password" type="password" {...reg('password')} />
        <TextField label="City" {...reg('city')} />
        <TextField label="State" {...reg('state')} />
        <TextField select label="I am joining as" defaultValue="PET_OWNER" {...reg('intendedRole')} sx={{ gridColumn: '1 / -1' }}>
          {ROLES.map((r) => <MenuItem key={r.value} value={r.value}>{r.label}</MenuItem>)}
        </TextField>
        <Typography variant="body2" color="text.secondary" sx={{ gridColumn: '1 / -1' }}>
          Doctors and organizations appear publicly only after PawCare verifies their registration documents.
        </Typography>
        <Button type="submit" variant="contained" size="large" disabled={isSubmitting} sx={{ gridColumn: '1 / -1' }}>
          {isSubmitting ? 'Creating account...' : 'Create account'}
        </Button>
        <Typography variant="caption" color="text.secondary" sx={{ gridColumn: '1 / -1', textAlign: 'center' }}>
          By creating an account you agree to the <Link to="/terms">Terms of Use</Link> and <Link to="/privacy">Privacy Policy</Link>.
        </Typography>
      </Box>
      <Box sx={{ mt: 2, textAlign: 'center' }}>Already registered? <MuiLink component={Link} to="/login">Log in</MuiLink></Box>
    </AuthShell>
  );
}
