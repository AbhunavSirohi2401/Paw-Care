import { Alert, Box, Button, Link as MuiLink, TextField } from '@mui/material';
import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../../services/api';
import AuthShell from './AuthShell';

export default function ResetPasswordPage() {
  const [params] = useSearchParams();
  const [pw, setPw] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    try { setMsg((await api.reset(params.get('token') ?? '', pw)).message); } catch (x) { setErr(x instanceof Error ? x.message : 'Failed'); }
  };
  return (
    <AuthShell title="Choose a new password">
      {msg && <Alert severity="success" sx={{ mb: 2 }}>{msg} <MuiLink component={Link} to="/login">Log in</MuiLink></Alert>}
      {err && <Alert severity="error" sx={{ mb: 2 }}>{err}</Alert>}
      <Box component="form" onSubmit={submit} sx={{ display: 'grid', gap: 2, mt: 2 }}>
        <TextField label="New password" type="password" required value={pw} onChange={(e) => setPw(e.target.value)}
          helperText="At least 8 characters with letters and numbers" />
        <Button type="submit" variant="contained">Update password</Button>
      </Box>
    </AuthShell>
  );
}
