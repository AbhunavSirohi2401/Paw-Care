import { Alert, Box, Button, Link as MuiLink, TextField } from '@mui/material';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import AuthShell from './AuthShell';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);
  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setErr('');
    try { setMsg((await api.forgot(email)).message); } catch (x) { setErr(x instanceof Error ? x.message : 'Failed'); } finally { setBusy(false); }
  };
  return (
    <AuthShell title="Reset your password" subtitle="We'll email you a secure reset link valid for 30 minutes.">
      {msg && <Alert severity="success" sx={{ mb: 2 }}>{msg}</Alert>}
      {err && <Alert severity="error" sx={{ mb: 2 }}>{err}</Alert>}
      <Box component="form" onSubmit={submit} sx={{ display: 'grid', gap: 2 }}>
        <TextField label="Email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        <Button type="submit" variant="contained" disabled={busy}>Send reset link</Button>
      </Box>
      <Box sx={{ mt: 2 }}><MuiLink component={Link} to="/login">Back to login</MuiLink></Box>
    </AuthShell>
  );
}
