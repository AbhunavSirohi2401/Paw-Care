import {
  Alert, Badge, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, MenuItem,
  Stack, TextField, Typography,
} from '@mui/material';
import ShoppingCart from '@mui/icons-material/ShoppingCart';
import Remove from '@mui/icons-material/Remove';
import Add from '@mui/icons-material/Add';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import type { MedicineView } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import { fmtDate, inr, label } from '../../utils/format';

type CartLine = { view: MedicineView; qty: number };

export default function PharmacyPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const user = useAuth((s) => s.user);
  const [q, setQ] = useState('');
  const [applied, setApplied] = useState('');
  const [cart, setCart] = useState<CartLine[]>([]);
  const [checkout, setCheckout] = useState(false);
  const [rxId, setRxId] = useState(params.get('rx') ?? '');
  const [address, setAddress] = useState(user?.city ?? '');
  const [busy, setBusy] = useState(false);
  const meds = useQuery({ queryKey: ['medicines', applied, params.get('pharmacy')], queryFn: () => api.medicines({ q: applied, pharmacyId: params.get('pharmacy') }) });
  const rx = useQuery({ queryKey: ['rx', 'mine'], queryFn: api.myPrescriptions, enabled: !!user });

  const pharmacyId = cart[0]?.view.medicine.pharmacyId;
  const add = (v: MedicineView) => {
    if (pharmacyId && pharmacyId !== v.medicine.pharmacyId) { toast.info('Your cart has items from another pharmacy. Place that order first.'); return; }
    setCart((c) => {
      const ex = c.find((l) => l.view.medicine.id === v.medicine.id);
      return ex ? c.map((l) => (l === ex ? { ...l, qty: Math.min(l.qty + 1, v.medicine.stock) } : l)) : [...c, { view: v, qty: 1 }];
    });
  };
  const setQty = (id: string, qty: number) => setCart((c) => c.map((l) => (l.view.medicine.id === id ? { ...l, qty } : l)).filter((l) => l.qty > 0));
  const total = cart.reduce((s, l) => s + l.qty * Number(l.view.medicine.price), 0);
  const needsRx = cart.some((l) => l.view.medicine.prescriptionRequired);

  const place = async () => {
    setBusy(true);
    try {
      await api.placeOrder({ pharmacyId, items: cart.map((l) => ({ medicineId: l.view.medicine.id, quantity: l.qty })), prescriptionId: rxId || null, deliveryAddress: address });
      toast.success('Order placed');
      setCart([]);
      navigate('/pharmacy/orders');
    } catch (e) { toast.error(e); } finally { setBusy(false); }
  };

  return (
    <Box>
      <PageHeader title="Pharmacy" subtitle="Medicines from verified pharmacies. Prescription medicines require a valid prescription from your vet."
        actions={<>
          {user && <Button component={Link} to="/pharmacy/orders">My orders</Button>}
          <Button variant="contained" startIcon={<Badge badgeContent={cart.length} color="error"><ShoppingCart /></Badge>} disabled={!cart.length}
            onClick={() => (user ? setCheckout(true) : navigate('/login?next=/pharmacy'))}>Cart {cart.length ? inr(total) : ''}</Button>
        </>} />
      <Card sx={{ mb: 2 }}><CardContent component="form" onSubmit={(e) => { e.preventDefault(); setApplied(q); }} sx={{ display: 'flex', gap: 1 }}>
        <TextField label="Search medicines, supplements..." value={q} onChange={(e) => setQ(e.target.value)} />
        <Button type="submit" variant="contained">Search</Button>
      </CardContent></Card>
      {meds.isLoading ? <Loading rows={6} /> : !meds.data?.length ? <EmptyState title="No medicines found" /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 2 }}>
          {meds.data.map((v) => {
            const m = v.medicine;
            return (
              <Card key={m.id} sx={{ display: 'flex', flexDirection: 'column' }}><CardContent sx={{ flexGrow: 1 }}>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1 }}>
                  <Typography fontWeight={600}>{m.name}</Typography>
                  {m.prescriptionRequired && <Chip size="small" color="warning" label="Rx" />}
                </Box>
                <Typography variant="body2" color="text.secondary">{m.manufacturer} - {label(m.category)}</Typography>
                <Typography variant="body2" color="text.secondary">{v.pharmacyName}, {v.pharmacyCity}</Typography>
                <Typography variant="caption" color="text.secondary">Batch {m.batchNumber ?? '-'} - Exp {fmtDate(m.expiryDate)}</Typography>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mt: 1 }}>
                  <Typography variant="h6">{inr(m.price)}</Typography>
                  {m.stock > 0 ? <Button variant="outlined" onClick={() => add(v)}>Add</Button> : <Chip label="Out of stock" />}
                </Box>
              </CardContent></Card>
            );
          })}
        </Box>
      )}
      <Typography variant="body2" color="text.secondary" sx={{ mt: 3 }}>Use medicines only as directed by a qualified veterinarian. PawCare does not provide medical advice.</Typography>

      <Dialog open={checkout} onClose={() => setCheckout(false)} fullWidth maxWidth="sm">
        <DialogTitle>Checkout - {cart[0]?.view.pharmacyName}</DialogTitle>
        <DialogContent dividers>
          {cart.map((l) => (
            <Box key={l.view.medicine.id} sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 1 }}>
              <Typography sx={{ flexGrow: 1 }}>{l.view.medicine.name} {l.view.medicine.prescriptionRequired && <Chip size="small" color="warning" label="Rx" />}</Typography>
              <IconButton size="small" onClick={() => setQty(l.view.medicine.id, l.qty - 1)} aria-label="Decrease"><Remove /></IconButton>
              <Typography>{l.qty}</Typography>
              <IconButton size="small" onClick={() => setQty(l.view.medicine.id, Math.min(l.qty + 1, l.view.medicine.stock))} aria-label="Increase"><Add /></IconButton>
              <Typography sx={{ width: 80, textAlign: 'right' }}>{inr(l.qty * Number(l.view.medicine.price))}</Typography>
            </Box>
          ))}
          <Typography variant="h6" sx={{ textAlign: 'right', my: 1 }}>Total {inr(total)}</Typography>
          <Stack spacing={2}>
            {needsRx && (
              <>
                <Alert severity="warning">Your cart has prescription medicines. Select a valid prescription issued by your vet.</Alert>
                <TextField select label="Prescription" value={rxId} onChange={(e) => setRxId(e.target.value)}>
                  {(rx.data ?? []).map((r) => (
                    <MenuItem key={r.prescription.id} value={r.prescription.id} disabled={!r.valid}>
                      {r.petName} - Dr. {r.prescription.doctorName} - {fmtDate(r.prescription.issuedDate)} {r.valid ? '' : '(expired)'}
                    </MenuItem>
                  ))}
                </TextField>
              </>
            )}
            <TextField label="Delivery address" value={address} onChange={(e) => setAddress(e.target.value)} multiline minRows={2} />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCheckout(false)}>Back</Button>
          <Button variant="contained" disabled={busy || !address || (needsRx && !rxId)} onClick={place}>{busy ? 'Placing...' : 'Place order (pay on delivery)'}</Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
