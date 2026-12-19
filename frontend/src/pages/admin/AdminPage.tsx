import { Box, Button, Card, CardContent, Checkbox, Chip, FormControlLabel, MenuItem, Pagination, Stack, Switch, Tab, Tabs, TextField, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../../services/api';
import { toast } from '../../store/toast';
import type { Role, User } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { fmtDate, fmtDateTime, inr, label } from '../../utils/format';

const ROLES: Role[] = ['PET_OWNER', 'DOCTOR', 'ORG_MANAGER', 'SELLER', 'DISEASE_MANAGER', 'ADMIN'];

function Row({ children }: { children: React.ReactNode }) {
  return <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, py: 1.25, borderBottom: '1px solid #f1f5f9', flexWrap: 'wrap' }}>{children}</Box>;
}

function Overview() {
  const q = useQuery({ queryKey: ['admin', 'stats'], queryFn: api.adminStats });
  if (q.isLoading) return <Loading />;
  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 2 }}>
      {Object.entries(q.data ?? {}).map(([k, v]) => (
        <Card key={k}><CardContent>
          <Typography variant="h4" fontWeight={700}>{v}</Typography>
          <Typography color="text.secondary">{label(k.replace(/([A-Z])/g, '_$1'))}</Typography>
        </CardContent></Card>
      ))}
    </Box>
  );
}

function Verifications() {
  const qc = useQueryClient();
  const [target, setTarget] = useState<{ kind: 'doctor' | 'org'; id: string; name: string } | null>(null);
  const q = useQuery({ queryKey: ['admin', 'verifications'], queryFn: api.verifications });
  if (q.isLoading) return <Loading />;
  const empty = !q.data?.doctors.length && !q.data?.organizations.length;
  return (
    <>
      {empty ? <EmptyState title="Verification queue is empty" /> : (
        <Stack spacing={2}>
          {q.data?.doctors.map((d) => (
            <Card key={d.id}><CardContent>
              <Row>
                <Box sx={{ flexGrow: 1 }}>
                  <Typography fontWeight={600}>Dr. {d.fullName} <Chip size="small" label="Doctor" sx={{ ml: 1 }} /></Typography>
                  <Typography variant="body2" color="text.secondary">{d.qualification} - Reg. no. {d.registrationNumber ?? 'not provided'} - {d.specialization} - {d.experienceYears} yrs - {d.city}</Typography>
                </Box>
                <StatusChip status={d.verificationStatus} />
                <Button variant="contained" size="small" onClick={() => setTarget({ kind: 'doctor', id: d.id, name: `Dr. ${d.fullName}` })}>Review</Button>
              </Row>
            </CardContent></Card>
          ))}
          {q.data?.organizations.map((o) => (
            <Card key={o.id}><CardContent>
              <Row>
                <Box sx={{ flexGrow: 1 }}>
                  <Typography fontWeight={600}>{o.name} <Chip size="small" label={label(o.type)} sx={{ ml: 1 }} /></Typography>
                  <Typography variant="body2" color="text.secondary">Reg. no. {o.registrationNumber ?? 'not provided'} - {o.city} {o.phone && `- ${o.phone}`}</Typography>
                </Box>
                <StatusChip status={o.verificationStatus} />
                <Button variant="contained" size="small" onClick={() => setTarget({ kind: 'org', id: o.id, name: o.name })}>Review</Button>
              </Row>
            </CardContent></Card>
          ))}
        </Stack>
      )}
      <FormDialog open={!!target} title={`Verify ${target?.name ?? ''}`} onClose={() => setTarget(null)} submitText="Save decision" initial={{ status: 'VERIFIED' }}
        intro="Check the registration number against the relevant council or licensing authority before verifying."
        fields={[{ name: 'status', label: 'Decision', type: 'select', required: true, options: ['VERIFIED', 'REJECTED', 'SUSPENDED', 'PENDING'] },
          { name: 'notes', label: 'Notes (shared with the applicant)', type: 'textarea' }]}
        onSubmit={async (v) => {
          if (target!.kind === 'doctor') await api.verifyDoctor(target!.id, v); else await api.verifyOrg(target!.id, v);
          toast.success('Decision saved'); qc.invalidateQueries({ queryKey: ['admin'] });
        }} />
    </>
  );
}

function Moderation() {
  const qc = useQueryClient();
  const [status, setStatus] = useState('PENDING_APPROVAL');
  const [target, setTarget] = useState<string | null>(null);
  const q = useQuery({ queryKey: ['admin', 'listings', status], queryFn: () => api.moderationListings(status) });
  const posts = useQuery({ queryKey: ['admin', 'posts'], queryFn: api.reportedPosts });
  return (
    <>
      <TextField select size="small" label="Listing status" value={status} onChange={(e) => setStatus(e.target.value)} sx={{ mb: 2, width: 240 }}>
        {['PENDING_APPROVAL', 'SUSPENDED', 'APPROVED', 'REJECTED'].map((s) => <MenuItem key={s} value={s}>{label(s)}</MenuItem>)}
      </TextField>
      {q.isLoading ? <Loading /> : !q.data?.length ? <EmptyState title="Nothing to moderate here" /> : (
        <Stack spacing={2}>{q.data.map(({ listing: l, reports }) => (
          <Card key={l.id}><CardContent>
            <Row>
              <Box sx={{ flexGrow: 1 }}>
                <Typography fontWeight={600}>{l.title}</Typography>
                <Typography variant="body2" color="text.secondary">{label(l.animalType)} {l.breed} - {l.ageMonths ?? '?'} months - {inr(l.price)} - {l.city} - seller {l.sellerName}</Typography>
                <Typography variant="body2" sx={{ mt: 0.5 }}>{l.description}</Typography>
                {l.healthInfo && <Typography variant="body2"><b>Health:</b> {l.healthInfo}</Typography>}
                {!!reports.length && <Typography variant="body2" color="error" sx={{ mt: 0.5 }}>Reports: {reports.map((r) => r.reason).join('; ')}</Typography>}
              </Box>
              <StatusChip status={l.status} />
              <Button size="small" variant="contained" onClick={() => setTarget(l.id)}>Moderate</Button>
            </Row>
          </CardContent></Card>
        ))}</Stack>
      )}
      <Typography variant="h6" sx={{ mt: 4, mb: 1 }}>Reported community posts</Typography>
      {!posts.data?.length ? <Typography color="text.secondary">No reported posts.</Typography> : <Card><CardContent>
        {posts.data.map((p) => (
          <Row key={p.id}>
            <Typography sx={{ flexGrow: 1 }}><b>{p.authorName}:</b> {p.content.slice(0, 160)}</Typography>
            <Button size="small" color="error" onClick={async () => { await api.hidePost(p.id, true); qc.invalidateQueries({ queryKey: ['admin', 'posts'] }); toast.success('Post hidden'); }}>Hide</Button>
            <Button size="small" onClick={async () => { await api.hidePost(p.id, false); qc.invalidateQueries({ queryKey: ['admin', 'posts'] }); toast.success('Reports cleared'); }}>Keep</Button>
          </Row>
        ))}
      </CardContent></Card>}
      <FormDialog open={!!target} title="Moderate listing" onClose={() => setTarget(null)} initial={{ status: 'APPROVED' }}
        fields={[{ name: 'status', label: 'Decision', type: 'select', required: true, options: ['APPROVED', 'REJECTED', 'SUSPENDED'] },
          { name: 'notes', label: 'Notes to seller', type: 'textarea' }]}
        onSubmit={async (v) => { await api.moderateListing(target!, v); toast.success('Seller notified'); qc.invalidateQueries({ queryKey: ['admin'] }); }} />
    </>
  );
}

function Users() {
  const qc = useQueryClient();
  const [q, setQ] = useState('');
  const [edit, setEdit] = useState<User | null>(null);
  const [roles, setRoles] = useState<Role[]>([]);
  const users = useQuery({ queryKey: ['admin', 'users', q], queryFn: () => api.adminUsers(q) });
  return (
    <>
      <TextField label="Search name or email" value={q} onChange={(e) => setQ(e.target.value)} sx={{ mb: 2, maxWidth: 360 }} />
      {users.isLoading ? <Loading /> : <Card><CardContent>
        {users.data?.content.map((u) => (
          <Row key={u.id}>
            <Box sx={{ flexGrow: 1 }}>
              <Typography fontWeight={600}>{u.fullName}</Typography>
              <Typography variant="body2" color="text.secondary">{u.email} - joined {fmtDate(u.createdAt)} {u.lastLoginAt && `- last login ${fmtDateTime(u.lastLoginAt)}`}</Typography>
            </Box>
            <Stack direction="row" spacing={0.5} sx={{ flexWrap: 'wrap', gap: 0.5 }}>{u.roles.map((r) => <Chip key={r} size="small" label={label(r)} />)}</Stack>
            <Button size="small" onClick={() => { setEdit(u); setRoles(u.roles); }}>Roles</Button>
            <FormControlLabel label={u.active ? 'Active' : 'Disabled'} control={<Switch checked={u.active} onChange={async (e) => {
              try { await api.setUserActive(u.id, e.target.checked); qc.invalidateQueries({ queryKey: ['admin', 'users'] }); } catch (err) { toast.error(err); }
            }} />} />
          </Row>
        ))}
      </CardContent></Card>}
      {edit && (
        <Card sx={{ mt: 2 }}><CardContent>
          <Typography variant="h6">Roles for {edit.fullName}</Typography>
          <Box sx={{ display: 'flex', flexWrap: 'wrap' }}>
            {ROLES.map((r) => <FormControlLabel key={r} label={label(r)} control={<Checkbox checked={roles.includes(r)}
              onChange={(e) => setRoles(e.target.checked ? [...roles, r] : roles.filter((x) => x !== r))} />} />)}
          </Box>
          <Stack direction="row" spacing={1}>
            <Button variant="contained" disabled={!roles.length} onClick={async () => {
              try { await api.setUserRoles(edit.id, roles); toast.success('Roles updated'); setEdit(null); qc.invalidateQueries({ queryKey: ['admin', 'users'] }); } catch (e) { toast.error(e); }
            }}>Save roles</Button>
            <Button onClick={() => setEdit(null)}>Cancel</Button>
          </Stack>
        </CardContent></Card>
      )}
    </>
  );
}

function AuditLogs() {
  const [page, setPage] = useState(0);
  const q = useQuery({ queryKey: ['admin', 'audit', page], queryFn: () => api.auditLogs(page) });
  if (q.isLoading) return <Loading />;
  return (
    <Card><CardContent>
      {q.data?.content.map((l) => (
        <Row key={l.id}>
          <Typography variant="body2" sx={{ width: 170, color: 'text.secondary' }}>{fmtDateTime(l.createdAt)}</Typography>
          <Chip size="small" label={l.action} />
          <Typography variant="body2" sx={{ flexGrow: 1 }}>{l.actorEmail ?? 'system'} {l.entityType && `- ${l.entityType}`} {l.details && `- ${l.details}`}</Typography>
          <Typography variant="caption" color="text.secondary">{l.ip}</Typography>
        </Row>
      ))}
      {(q.data?.totalPages ?? 0) > 1 && <Pagination sx={{ mt: 2 }} count={q.data!.totalPages} page={page + 1} onChange={(_, p) => setPage(p - 1)} />}
    </CardContent></Card>
  );
}

export default function AdminPage() {
  const [tab, setTab] = useState(0);
  return (
    <Box>
      <PageHeader title="Admin console" subtitle="Verification, moderation, users and audit trail." />
      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }} variant="scrollable">
        <Tab label="Overview" /><Tab label="Verification queue" /><Tab label="Moderation" /><Tab label="Users & roles" /><Tab label="Audit log" />
      </Tabs>
      {tab === 0 && <Overview />}
      {tab === 1 && <Verifications />}
      {tab === 2 && <Moderation />}
      {tab === 3 && <Users />}
      {tab === 4 && <AuditLogs />}
    </Box>
  );
}
