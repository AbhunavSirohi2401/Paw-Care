import { Box, Button, Card, CardContent, Checkbox, Chip, FormControlLabel, Stack, TextField, Typography } from '@mui/material';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import { label } from '../../utils/format';

export default function ProfilePage() {
  const { user, setUser, logout } = useAuth();
  const navigate = useNavigate();
  const [closing, setClosing] = useState(false);
  const [p, setP] = useState({ fullName: user?.fullName ?? '', phone: user?.phone ?? '', city: user?.city ?? '', state: user?.state ?? '', country: user?.country ?? 'India', alertsOptIn: user?.alertsOptIn ?? true });
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '' });
  const [busy, setBusy] = useState(false);
  if (!user) return null;

  const save = async () => {
    setBusy(true);
    try { setUser(await api.updateMe(p)); toast.success('Profile saved'); } catch (e) { toast.error(e); } finally { setBusy(false); }
  };
  const change = async () => {
    try { toast.success((await api.changePassword(pw)).message); setPw({ currentPassword: '', newPassword: '' }); } catch (e) { toast.error(e); }
  };
  const f = (k: keyof typeof p) => ({ value: p[k] as string, onChange: (e: React.ChangeEvent<HTMLInputElement>) => setP({ ...p, [k]: e.target.value }) });

  return (
    <Box>
      <PageHeader title="My profile" subtitle={user.email} />
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '2fr 1fr' }, gap: 2 }}>
        <Card><CardContent>
          <Typography variant="h6" sx={{ mb: 2 }}>Personal details</Typography>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
            <TextField label="Full name" {...f('fullName')} />
            <TextField label="Phone" {...f('phone')} />
            <TextField label="City" {...f('city')} />
            <TextField label="State" {...f('state')} />
            <TextField label="Country" {...f('country')} />
          </Box>
          <FormControlLabel sx={{ mt: 1 }} control={<Checkbox checked={p.alertsOptIn} onChange={(e) => setP({ ...p, alertsOptIn: e.target.checked })} />}
            label="Notify me about verified disease alerts in my state" />
          <Box><Button variant="contained" onClick={save} disabled={busy || !p.fullName.trim()} sx={{ mt: 1 }}>Save profile</Button></Box>
        </CardContent></Card>
        <Stack spacing={2}>
          <Card><CardContent>
            <Typography variant="h6" sx={{ mb: 1 }}>Roles</Typography>
            <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', gap: 1 }}>{user.roles.map((r) => <Chip key={r} label={label(r)} />)}</Stack>
          </CardContent></Card>
          <Card><CardContent>
            <Typography variant="h6" sx={{ mb: 2 }}>Change password</Typography>
            <Stack spacing={2}>
              <TextField type="password" label="Current password" value={pw.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} />
              <TextField type="password" label="New password" helperText="At least 8 characters, with a letter and a number" value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} />
              <Button variant="outlined" onClick={change} disabled={!pw.currentPassword || !pw.newPassword}>Update password</Button>
            </Stack>
          </CardContent></Card>
          <Card><CardContent>
            <Typography variant="h6" sx={{ mb: 1 }}>Deactivate account</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>You will be signed out and unable to log in. To have your data deleted, contact support.</Typography>
            <Button color="error" variant="outlined" onClick={() => setClosing(true)}>Deactivate my account</Button>
          </CardContent></Card>
        </Stack>
      </Box>
      <ConfirmDialog open={closing} danger title="Deactivate your account?" confirmText="Deactivate"
        message="You will be signed out immediately and will not be able to log in again."
        onClose={() => setClosing(false)}
        onConfirm={async () => { try { await api.deactivateMe(); logout(); navigate('/', { replace: true }); } catch (e) { toast.error(e); } }} />
    </Box>
  );
}
