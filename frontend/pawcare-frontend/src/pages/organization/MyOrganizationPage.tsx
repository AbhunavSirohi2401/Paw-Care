import { Alert, Box, Button, Card, CardContent, Chip, MenuItem, Stack, Tab, Tabs, TextField, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { api } from '../../services/api';
import { toast } from '../../store/toast';
import type { Organization } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading, PageLoader } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { ANIMAL_TYPES, fmtDate, fmtDateTime, inr, label } from '../../utils/format';
import { ORG_FIELDS, toOrgBody } from './orgFields';

const FIELDS_WITH_FACILITIES = [...ORG_FIELDS, { name: 'facilitiesText', label: 'Facilities (comma separated)', full: true }];

function Row({ children }: { children: React.ReactNode }) {
  return <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, py: 1.25, borderBottom: '1px solid #f1f5f9', flexWrap: 'wrap' }}>{children}</Box>;
}

/* ---------------- per-type tabs ---------------- */

function HospitalTabs({ org }: { org: Organization }) {
  const qc = useQueryClient();
  const [tab, setTab] = useState(0);
  const [email, setEmail] = useState('');
  const doctors = useQuery({ queryKey: ['org-doctors', org.id], queryFn: () => api.orgDoctors(org.id) });
  const appts = useQuery({ queryKey: ['appointments', 'hospital', org.id], queryFn: () => api.appointments('hospital', org.id), enabled: tab === 1 });
  return (
    <>
      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}><Tab label="Doctors" /><Tab label="Appointments" /></Tabs>
      {tab === 0 && <Card><CardContent>
        <Box sx={{ display: 'flex', gap: 1, mb: 2 }}>
          <TextField label="Associate a doctor by email" value={email} onChange={(e) => setEmail(e.target.value)} />
          <Button variant="contained" onClick={async () => {
            try { await api.addOrgDoctor(org.id, email); setEmail(''); toast.success('Doctor associated'); qc.invalidateQueries({ queryKey: ['org-doctors', org.id] }); } catch (e) { toast.error(e); }
          }}>Add</Button>
        </Box>
        {doctors.isLoading ? <Loading /> : !doctors.data?.length ? <Typography color="text.secondary">No doctors associated yet.</Typography> : doctors.data.map(({ doctor: d }) => (
          <Row key={d.id}>
            <Typography sx={{ flexGrow: 1 }}><b>Dr. {d.fullName}</b> - {d.specialization}</Typography>
            <StatusChip status={d.verificationStatus} />
            <Button size="small" color="error" onClick={async () => { await api.removeOrgDoctor(org.id, d.id); qc.invalidateQueries({ queryKey: ['org-doctors', org.id] }); }}>Remove</Button>
          </Row>
        ))}
      </CardContent></Card>}
      {tab === 1 && <Card><CardContent>
        {appts.isLoading ? <Loading /> : !appts.data?.length ? <Typography color="text.secondary">No appointments yet.</Typography> : appts.data.map((a) => (
          <Row key={a.id}>
            <Typography sx={{ flexGrow: 1 }}><b>{fmtDateTime(a.startTime)}</b> - {a.petName} ({a.ownerName}) with Dr. {a.doctorName} - {label(a.consultationType)}</Typography>
            <StatusChip status={a.status} />
          </Row>
        ))}
      </CardContent></Card>}
    </>
  );
}

function LabTabs({ org }: { org: Organization }) {
  const qc = useQueryClient();
  const [tab, setTab] = useState(0);
  const [add, setAdd] = useState(false);
  const [report, setReport] = useState<string | null>(null);
  const tests = useQuery({ queryKey: ['lab-tests', org.id], queryFn: () => api.labTests(org.id) });
  const bookings = useQuery({ queryKey: ['lab-bookings', 'lab', org.id], queryFn: () => api.labBookings('lab', org.id) });
  const refresh = () => qc.invalidateQueries({ queryKey: ['lab-bookings', 'lab', org.id] });
  const status = async (id: string, s: string) => { try { await api.labBookingStatus(id, s); refresh(); } catch (e) { toast.error(e); } };
  return (
    <>
      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}><Tab label="Bookings" /><Tab label="Test catalogue" /></Tabs>
      {tab === 0 && <Card><CardContent>
        {bookings.isLoading ? <Loading /> : !bookings.data?.length ? <Typography color="text.secondary">No bookings yet.</Typography> : bookings.data.map((b) => (
          <Row key={b.id}>
            <Box sx={{ flexGrow: 1 }}>
              <Typography><b>{b.testName}</b> - {b.petName} ({b.ownerName})</Typography>
              <Typography variant="body2" color="text.secondary">{fmtDateTime(b.scheduledAt)} - {b.homeCollection ? `Home collection: ${b.address ?? ''}` : 'At lab'} - {inr(b.price)}</Typography>
            </Box>
            <StatusChip status={b.status} />
            {b.status === 'BOOKED' && <Button size="small" onClick={() => status(b.id, 'CONFIRMED')}>Confirm</Button>}
            {b.status === 'CONFIRMED' && <Button size="small" onClick={() => status(b.id, 'SAMPLE_COLLECTED')}>Sample collected</Button>}
            {['CONFIRMED', 'SAMPLE_COLLECTED'].includes(b.status) && <Button size="small" variant="contained" onClick={() => setReport(b.id)}>Upload report</Button>}
            {['BOOKED', 'CONFIRMED'].includes(b.status) && <Button size="small" color="error" onClick={() => status(b.id, 'CANCELLED')}>Cancel</Button>}
          </Row>
        ))}
      </CardContent></Card>}
      {tab === 1 && <Card><CardContent>
        <Button variant="contained" sx={{ mb: 2 }} onClick={() => setAdd(true)}>Add test</Button>
        {tests.data?.map((t) => (
          <Row key={t.id}>
            <Typography sx={{ flexGrow: 1 }}><b>{t.name}</b> - {label(t.category)} - {inr(t.price)} - {t.turnaroundHours}h {t.homeCollection && '- home collection'}</Typography>
            <Button size="small" color="error" onClick={async () => { await api.deleteLabTest(org.id, t.id); qc.invalidateQueries({ queryKey: ['lab-tests', org.id] }); }}>Remove</Button>
          </Row>
        ))}
      </CardContent></Card>}
      <FormDialog open={add} title="Add diagnostic test" onClose={() => setAdd(false)} initial={{ turnaroundHours: 24, category: 'BLOOD' }}
        fields={[{ name: 'name', label: 'Test name', required: true }, { name: 'category', label: 'Category', type: 'select', required: true, options: ['BLOOD', 'URINE', 'STOOL', 'IMAGING', 'SKIN', 'PATHOLOGY', 'OTHER'] },
          { name: 'sampleType', label: 'Sample type' }, { name: 'price', label: 'Price (INR)', type: 'number', required: true, min: 0 },
          { name: 'turnaroundHours', label: 'Turnaround (hours)', type: 'number' }, { name: 'homeCollection', label: 'Home collection available', type: 'checkbox' },
          { name: 'description', label: 'Description', type: 'textarea' }]}
        onSubmit={async (v) => { await api.addLabTest(org.id, v); qc.invalidateQueries({ queryKey: ['lab-tests', org.id] }); }} />
      <FormDialog open={!!report} title="Upload lab report" onClose={() => setReport(null)} submitText="Publish report"
        intro="The report is added to the pet's medical record and the owner is notified."
        fields={[{ name: 'summary', label: 'Findings / summary', type: 'textarea', required: true }, { name: 'reportUrl', label: 'Report file URL (PDF link)', full: true }]}
        onSubmit={async (v) => { await api.uploadLabReport({ ...v, bookingId: report }); toast.success('Report published'); refresh(); }} />
    </>
  );
}

const NEXT: Record<string, string> = { PLACED: 'CONFIRMED', CONFIRMED: 'PACKED', PACKED: 'OUT_FOR_DELIVERY', OUT_FOR_DELIVERY: 'DELIVERED' };

function PharmacyTabs({ org }: { org: Organization }) {
  const qc = useQueryClient();
  const [tab, setTab] = useState(0);
  const [edit, setEdit] = useState<Record<string, unknown> | null>(null);
  const inv = useQuery({ queryKey: ['inventory', org.id], queryFn: () => api.pharmacyInventory(org.id) });
  const orders = useQuery({ queryKey: ['orders', 'pharmacy', org.id], queryFn: () => api.orders('pharmacy', org.id) });
  const status = async (id: string, s: string) => {
    try { await api.orderStatus(id, s); qc.invalidateQueries({ queryKey: ['orders', 'pharmacy', org.id] }); qc.invalidateQueries({ queryKey: ['inventory', org.id] }); } catch (e) { toast.error(e); }
  };
  return (
    <>
      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}><Tab label="Orders" /><Tab label="Inventory" /></Tabs>
      {tab === 0 && <Card><CardContent>
        {orders.isLoading ? <Loading /> : !orders.data?.length ? <Typography color="text.secondary">No orders yet.</Typography> : orders.data.map((o) => (
          <Row key={o.id}>
            <Box sx={{ flexGrow: 1 }}>
              <Typography><b>{o.ownerName}</b> - {inr(o.total)} - {fmtDateTime(o.createdAt)} {o.prescriptionId && <Chip size="small" label="Rx attached" sx={{ ml: 1 }} />}</Typography>
              <Typography variant="body2" color="text.secondary">{o.items.map((i) => `${i.medicineName} x${i.quantity}`).join(', ')} - {o.deliveryAddress}</Typography>
            </Box>
            <StatusChip status={o.status} />
            {NEXT[o.status] && <Button size="small" variant="contained" onClick={() => status(o.id, NEXT[o.status])}>Mark {label(NEXT[o.status]).toLowerCase()}</Button>}
            {!['DELIVERED', 'CANCELLED'].includes(o.status) && <Button size="small" color="error" onClick={() => status(o.id, 'CANCELLED')}>Cancel</Button>}
          </Row>
        ))}
      </CardContent></Card>}
      {tab === 1 && <Card><CardContent>
        <Button variant="contained" sx={{ mb: 2 }} onClick={() => setEdit({ stock: 10, category: 'GENERAL' })}>Add medicine</Button>
        {inv.data?.map((m) => (
          <Row key={m.id}>
            <Typography sx={{ flexGrow: 1 }}><b>{m.name}</b> - {inr(m.price)} - stock {m.stock} {m.prescriptionRequired && '- Rx'} {m.expiryDate && `- exp ${fmtDate(m.expiryDate)}`}</Typography>
            {m.stock < 5 && <Chip size="small" color="warning" label="Low stock" />}
            <Button size="small" onClick={() => setEdit({ ...m })}>Edit</Button>
            <Button size="small" color="error" onClick={async () => { await api.deleteMedicine(org.id, m.id); qc.invalidateQueries({ queryKey: ['inventory', org.id] }); }}>Remove</Button>
          </Row>
        ))}
      </CardContent></Card>}
      <FormDialog open={!!edit} title={edit?.id ? 'Edit medicine' : 'Add medicine'} onClose={() => setEdit(null)} initial={edit ?? {}}
        fields={[{ name: 'name', label: 'Name', required: true }, { name: 'manufacturer', label: 'Manufacturer' },
          { name: 'category', label: 'Category', type: 'select', options: ['GENERAL', 'ANTIBIOTIC', 'DEWORMER', 'ANTI_PARASITIC', 'SUPPLEMENT', 'VACCINE', 'PAIN_RELIEF', 'SKIN_CARE'] },
          { name: 'price', label: 'Price (INR)', type: 'number', required: true, min: 0 }, { name: 'stock', label: 'Stock', type: 'number', required: true, min: 0 },
          { name: 'batchNumber', label: 'Batch number' }, { name: 'expiryDate', label: 'Expiry date', type: 'date' },
          { name: 'prescriptionRequired', label: 'Prescription required', type: 'checkbox' }, { name: 'description', label: 'Description', type: 'textarea' }]}
        onSubmit={async (v) => {
          if (edit?.id) await api.updateMedicine(org.id, String(edit.id), v); else await api.addMedicine(org.id, v);
          qc.invalidateQueries({ queryKey: ['inventory', org.id] });
        }} />
    </>
  );
}

function HubTabs({ org }: { org: Organization }) {
  const qc = useQueryClient();
  const [tab, setTab] = useState(0);
  const [add, setAdd] = useState(false);
  const [decide, setDecide] = useState<{ id: string; status: string } | null>(null);
  const listings = useQuery({ queryKey: ['org-adoption', org.id], queryFn: () => api.orgAdoptionListings(org.id) });
  const apps = useQuery({ queryKey: ['applications', org.id], queryFn: () => api.applications(org.id) });
  const refresh = () => { qc.invalidateQueries({ queryKey: ['org-adoption', org.id] }); qc.invalidateQueries({ queryKey: ['applications', org.id] }); };
  return (
    <>
      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}><Tab label="Applications" /><Tab label="Animals" /></Tabs>
      {tab === 0 && <Card><CardContent>
        {apps.isLoading ? <Loading /> : !apps.data?.length ? <Typography color="text.secondary">No applications yet.</Typography> : apps.data.map((a) => (
          <Row key={a.id}>
            <Box sx={{ flexGrow: 1 }}>
              <Typography><b>{a.applicantName}</b> for {a.listingName} - {fmtDate(a.createdAt)}</Typography>
              <Typography variant="body2" color="text.secondary">{a.message} {a.homeType && `- Home: ${a.homeType}`} {a.hasOtherPets && '- has other pets'} {a.phone && `- ${a.phone}`}</Typography>
            </Box>
            <StatusChip status={a.status} />
            {!['COMPLETED', 'REJECTED', 'WITHDRAWN'].includes(a.status) && (
              <TextField select size="small" label="Update" value="" sx={{ width: 180 }} onChange={(e) => setDecide({ id: a.id, status: e.target.value })}>
                {['UNDER_REVIEW', 'INTERVIEW_SCHEDULED', 'APPROVED', 'REJECTED', 'COMPLETED'].filter((s) => s !== a.status).map((s) => <MenuItem key={s} value={s}>{label(s)}</MenuItem>)}
              </TextField>
            )}
          </Row>
        ))}
      </CardContent></Card>}
      {tab === 1 && <Card><CardContent>
        <Button variant="contained" sx={{ mb: 2 }} onClick={() => setAdd(true)}>List an animal</Button>
        {listings.data?.map((l) => (
          <Row key={l.id}>
            <Typography sx={{ flexGrow: 1 }}><b>{l.name}</b> - {label(l.animalType)} {l.breed && `(${l.breed})`} - {label(l.kind)}</Typography>
            <TextField select size="small" value={l.status} sx={{ width: 160 }} onChange={async (e) => { await api.adoptionListingStatus(l.id, e.target.value); refresh(); }}>
              {['AVAILABLE', 'RESERVED', 'ADOPTED', 'WITHDRAWN'].map((s) => <MenuItem key={s} value={s}>{label(s)}</MenuItem>)}
            </TextField>
          </Row>
        ))}
      </CardContent></Card>}
      <FormDialog open={!!decide} title={`Mark application ${label(decide?.status).toLowerCase()}`} onClose={() => setDecide(null)}
        fields={[{ name: 'notes', label: 'Note to applicant (optional)', type: 'textarea' }]}
        onSubmit={async (v) => { await api.updateApplication(decide!.id, { status: decide!.status, notes: v.notes }); toast.success('Applicant notified'); refresh(); }} />
      <FormDialog open={add} title="List an animal for adoption or foster" onClose={() => setAdd(false)} initial={{ kind: 'ADOPTION', animalType: 'DOG', city: org.city }}
        fields={[{ name: 'kind', label: 'Listing type', type: 'select', required: true, options: ['ADOPTION', 'FOSTER'] }, { name: 'name', label: 'Name', required: true },
          { name: 'animalType', label: 'Animal', type: 'select', required: true, options: ANIMAL_TYPES }, { name: 'breed', label: 'Breed' },
          { name: 'ageMonths', label: 'Age (months)', type: 'number', min: 0 }, { name: 'gender', label: 'Gender', type: 'select', options: ['MALE', 'FEMALE', 'UNKNOWN'] },
          { name: 'city', label: 'City', required: true }, { name: 'photoUrl', label: 'Photo URL' },
          { name: 'healthStatus', label: 'Health status', type: 'textarea' }, { name: 'vaccinationDetails', label: 'Vaccinations', type: 'textarea' },
          { name: 'rescueBackground', label: 'Rescue story', type: 'textarea' }, { name: 'requirements', label: 'Adoption requirements', type: 'textarea' }]}
        onSubmit={async (v) => { await api.createAdoptionListing({ ...v, organizationId: org.id }); refresh(); }} />
    </>
  );
}

function ServiceTabs({ org }: { org: Organization }) {
  const qc = useQueryClient();
  const [add, setAdd] = useState(false);
  const services = useQuery({ queryKey: ['org-services', org.id], queryFn: () => api.orgServices(org.id) });
  return (
    <Card><CardContent>
      <Button variant="contained" sx={{ mb: 2 }} onClick={() => setAdd(true)}>Add service</Button>
      {!services.data?.length ? <Typography color="text.secondary">No services listed yet.</Typography> : services.data.map((s) => (
        <Row key={s.id}>
          <Typography sx={{ flexGrow: 1 }}><b>{s.name}</b> - {label(s.category)} {s.price != null && `- ${inr(s.price)}`} {s.durationMinutes && `- ${s.durationMinutes} min`}</Typography>
          <Button size="small" color="error" onClick={async () => { await api.deleteOrgService(org.id, s.id); qc.invalidateQueries({ queryKey: ['org-services', org.id] }); }}>Remove</Button>
        </Row>
      ))}
      <FormDialog open={add} title="Add a service" onClose={() => setAdd(false)} initial={{ category: 'GROOMING' }}
        fields={[{ name: 'name', label: 'Service name', required: true }, { name: 'category', label: 'Category', type: 'select', required: true, options: ['GROOMING', 'TRAINING', 'BOARDING', 'DAYCARE', 'WALKING', 'CONSULTATION', 'OTHER'] },
          { name: 'price', label: 'Price (INR)', type: 'number', min: 0 }, { name: 'durationMinutes', label: 'Duration (minutes)', type: 'number', min: 0 },
          { name: 'description', label: 'Description', type: 'textarea' }]}
        onSubmit={async (v) => { await api.addOrgService(org.id, v); qc.invalidateQueries({ queryKey: ['org-services', org.id] }); }} />
    </CardContent></Card>
  );
}

function Members({ org }: { org: Organization }) {
  const qc = useQueryClient();
  const [email, setEmail] = useState('');
  const m = useQuery({ queryKey: ['members', org.id], queryFn: () => api.orgMembers(org.id) });
  return (
    <Card sx={{ mt: 2 }}><CardContent>
      <Typography variant="h6" sx={{ mb: 1 }}>Staff members</Typography>
      {m.data?.map((x) => <Row key={x.id}><Typography sx={{ flexGrow: 1 }}>{x.name} - {x.email}</Typography><Chip size="small" label={label(x.memberRole)} /></Row>)}
      <Box sx={{ display: 'flex', gap: 1, mt: 2 }}>
        <TextField label="Add staff by registered email" value={email} onChange={(e) => setEmail(e.target.value)} />
        <Button onClick={async () => { try { await api.addOrgMember(org.id, email); setEmail(''); qc.invalidateQueries({ queryKey: ['members', org.id] }); } catch (e) { toast.error(e); } }}>Add</Button>
      </Box>
    </CardContent></Card>
  );
}

/* ---------------- page ---------------- */

export default function MyOrganizationPage() {
  const qc = useQueryClient();
  const [sel, setSel] = useState('');
  const [form, setForm] = useState<'new' | 'edit' | null>(null);
  const q = useQuery({ queryKey: ['orgs', 'mine'], queryFn: api.myOrgs });
  useEffect(() => { if (!sel && q.data?.length) setSel(q.data[0].id); }, [q.data, sel]);
  if (q.isLoading) return <PageLoader />;
  const org = q.data?.find((o) => o.id === sel);

  return (
    <Box>
      <PageHeader title="My organisation" subtitle="Manage your hospital, lab, pharmacy, shelter or service business."
        actions={<>
          {q.data && q.data.length > 1 && (
            <TextField select size="small" value={sel} onChange={(e) => setSel(e.target.value)} sx={{ minWidth: 220 }}>
              {q.data.map((o) => <MenuItem key={o.id} value={o.id}>{o.name}</MenuItem>)}
            </TextField>
          )}
          <Button variant="contained" onClick={() => setForm('new')}>Register organisation</Button>
        </>} />
      {!org ? (
        <EmptyState title="No organisation yet" description="Register your organisation. It becomes publicly visible after PawCare admin verification."
          action={<Button variant="contained" onClick={() => setForm('new')}>Register organisation</Button>} />
      ) : (
        <>
          <Card sx={{ mb: 2 }}><CardContent>
            <Box sx={{ display: 'flex', gap: 1, alignItems: 'center', flexWrap: 'wrap' }}>
              <Typography variant="h6" sx={{ flexGrow: 1 }}>{org.name}</Typography>
              <Chip label={label(org.type)} /><StatusChip status={org.verificationStatus} />
              <Button size="small" variant="outlined" onClick={() => setForm('edit')}>Edit details</Button>
            </Box>
            <Typography color="text.secondary">{[org.address, org.city, org.state].filter(Boolean).join(', ')} {org.phone && `- ${org.phone}`}</Typography>
            {org.verificationStatus !== 'VERIFIED' && (
              <Alert severity={org.verificationStatus === 'REJECTED' ? 'error' : 'info'} sx={{ mt: 1 }}>
                {org.verificationStatus === 'PENDING' ? 'Awaiting admin verification. Your organisation is hidden from public search until verified.' : `Status: ${label(org.verificationStatus)}. ${org.verificationNotes ?? ''}`}
              </Alert>
            )}
          </CardContent></Card>
          <Stack>
            {org.type === 'HOSPITAL' && <HospitalTabs org={org} />}
            {org.type === 'LABORATORY' && <LabTabs org={org} />}
            {org.type === 'PHARMACY' && <PharmacyTabs org={org} />}
            {org.type === 'WELFARE_HUB' && <HubTabs org={org} />}
            {org.type === 'SERVICE_PROVIDER' && <ServiceTabs org={org} />}
            {org.type === 'HOSPITAL' && <Box sx={{ mt: 2 }}><ServiceTabs org={org} /></Box>}
            <Members org={org} />
          </Stack>
        </>
      )}
      <FormDialog open={!!form} title={form === 'edit' ? 'Edit organisation' : 'Register organisation'} onClose={() => setForm(null)}
        fields={form === 'edit' ? FIELDS_WITH_FACILITIES.filter((f) => f.name !== 'type') : FIELDS_WITH_FACILITIES}
        initial={form === 'edit' && org ? { ...org, facilitiesText: org.facilities.join(', ') } : { type: 'HOSPITAL', animalTypes: ['DOG', 'CAT'] }}
        intro={form === 'new' ? 'New organisations are reviewed by PawCare admins before they appear publicly.' : undefined}
        onSubmit={async (v) => {
          const body = toOrgBody(v);
          if (form === 'edit' && org) await api.updateOrg(org.id, { ...body, type: org.type });
          else { const o = await api.createOrg(body); setSel(o.id); }
          toast.success('Saved'); qc.invalidateQueries({ queryKey: ['orgs'] });
        }} />
    </Box>
  );
}
