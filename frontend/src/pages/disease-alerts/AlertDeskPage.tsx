import { Alert, Box, Button, Card, CardContent, Chip, Link as MuiLink, Stack, Tab, Tabs, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../../services/api';
import { toast } from '../../store/toast';
import type { DiseaseAlert, DiseaseReport } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog, { type Field } from '../../components/forms/FormDialog';
import { ANIMAL_TYPES, fmtDate, fmtDateTime, label, timeAgo } from '../../utils/format';

const alertFields: Field[] = [
  { name: 'title', label: 'Alert title', required: true, full: true },
  { name: 'diseaseName', label: 'Disease name', required: true },
  { name: 'species', label: 'Species affected', type: 'multiselect', options: ANIMAL_TYPES },
  { name: 'status', label: 'Verification status', type: 'select', required: true, options: ['SUSPECTED', 'VERIFIED', 'CONFIRMED'],
    helper: 'CONFIRMED requires at least one authoritative source' },
  { name: 'severity', label: 'Severity', type: 'select', required: true, options: ['LOW', 'MEDIUM', 'HIGH'] },
  { name: 'city', label: 'City' },
  { name: 'state', label: 'State', required: true },
  { name: 'regionLabel', label: 'Region label (e.g. "Pune district")', full: true },
  { name: 'symptoms', label: 'Symptoms', type: 'textarea' },
  { name: 'transmission', label: 'Transmission', type: 'textarea' },
  { name: 'preventiveMeasures', label: 'Preventive measures', type: 'textarea' },
  { name: 'vaccinationInfo', label: 'Vaccination information', type: 'textarea' },
  { name: 'recommendedActions', label: 'Recommended actions for pet owners', type: 'textarea' },
  { name: 'sources', label: 'Sources (one per line)', type: 'textarea', helper: 'e.g. State Animal Husbandry Department bulletin, dated' },
];

const toBody = (v: Record<string, unknown>) => ({
  ...v, sources: String(v.sources ?? '').split('\n').map((s) => s.trim()).filter(Boolean),
});
const toForm = (a: DiseaseAlert) => ({ ...a, sources: a.sources.join('\n') });

export default function AlertDeskPage() {
  const qc = useQueryClient();
  const [tab, setTab] = useState(0);
  const [edit, setEdit] = useState<{ alert?: DiseaseAlert; report?: DiseaseReport } | null>(null);
  const [review, setReview] = useState<DiseaseReport | null>(null);
  const reports = useQuery({ queryKey: ['disease-reports', 'all'], queryFn: () => api.diseaseReports('all') });
  const alerts = useQuery({ queryKey: ['alerts', 'manage'], queryFn: api.allAlerts });
  const news = useQuery({ queryKey: ['news-desk'], queryFn: api.newsDesk, refetchInterval: (q) => (q.state.data?.running ? 5000 : 60_000) });
  const newsAct = async (fn: () => Promise<unknown>, msg: string) => {
    try { await fn(); toast.success(msg); qc.invalidateQueries({ queryKey: ['news-desk'] }); qc.invalidateQueries({ queryKey: ['disease-news'] }); refresh(); } catch (e) { toast.error(e); }
  };
  const refresh = () => { qc.invalidateQueries({ queryKey: ['alerts'] }); qc.invalidateQueries({ queryKey: ['disease-reports'] }); };
  const act = async (id: string, action: string, body?: unknown) => {
    try { await api.alertAction(id, action, body); toast.success('Updated'); refresh(); } catch (e) { toast.error(e); }
  };

  return (
    <Box>
      <PageHeader title="Disease alert desk" subtitle="Review community reports, draft alerts, verify and publish."
        actions={<Button variant="contained" onClick={() => setEdit({})}>New alert</Button>} />
      <Alert severity="warning" sx={{ mb: 2 }}>
        Publish only information you can attribute. Suspected concerns must stay labelled as suspected; CONFIRMED alerts need an authoritative source (government department, WOAH, or accredited lab).
      </Alert>
      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}>
        <Tab label={`Reports (${reports.data?.filter((r) => ['SUBMITTED', 'UNDER_REVIEW'].includes(r.status)).length ?? 0} open)`} />
        <Tab label="Alerts" />
        <Tab label={`News feed (${news.data?.items.length ?? 0})`} />
      </Tabs>
      {tab === 0 && (reports.isLoading ? <Loading /> : !reports.data?.length ? <EmptyState title="No reports" /> : (
        <Stack spacing={2}>{reports.data.map((r) => (
          <Card key={r.id}><CardContent>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1, flexWrap: 'wrap' }}>
              <Typography fontWeight={600}>{label(r.animalType)} - {r.suspectedDisease ?? 'Unknown illness'} - {r.city}, {r.state}</Typography>
              <StatusChip status={r.status} />
            </Box>
            <Typography variant="body2" color="text.secondary">By {r.reporterName} - {r.affectedCount} affected - observed {fmtDate(r.dateObserved)} - submitted {fmtDateTime(r.createdAt)}</Typography>
            <Typography sx={{ mt: 1 }}>{r.symptoms}</Typography>
            {r.reviewerNotes && <Typography variant="body2" sx={{ mt: 1 }}><b>Reviewer notes:</b> {r.reviewerNotes}</Typography>}
            <Stack direction="row" spacing={1} sx={{ mt: 1.5 }}>
              <Button size="small" variant="outlined" onClick={() => setReview(r)}>Review</Button>
              <Button size="small" onClick={() => setEdit({ report: r })}>Draft alert from report</Button>
            </Stack>
          </CardContent></Card>
        ))}</Stack>
      ))}
      {tab === 1 && (alerts.isLoading ? <Loading /> : !alerts.data?.length ? <EmptyState title="No alerts yet" /> : (
        <Stack spacing={2}>{alerts.data.map((a) => (
          <Card key={a.id}><CardContent>
            <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap', alignItems: 'center' }}>
              <Typography fontWeight={600} sx={{ flexGrow: 1 }}>{a.title}</Typography>
              <StatusChip status={a.status} />
              <Chip size="small" label={a.published ? 'Published' : 'Draft'} color={a.published ? 'success' : 'default'} />
            </Box>
            <Typography variant="body2" color="text.secondary">{a.diseaseName} - {a.regionLabel ?? a.state} - {label(a.severity)} - updated {fmtDate(a.updatedAt)} - {a.sources.length} source(s)</Typography>
            <Stack direction="row" spacing={1} sx={{ mt: 1.5, flexWrap: 'wrap', gap: 1 }}>
              <Button size="small" variant="outlined" onClick={() => setEdit({ alert: a })}>Edit</Button>
              {a.status !== 'VERIFIED' && <Button size="small" onClick={() => act(a.id, 'verify', { status: 'VERIFIED' })}>Mark verified</Button>}
              {a.status !== 'CONFIRMED' && <Button size="small" onClick={() => act(a.id, 'verify', { status: 'CONFIRMED' })}>Mark confirmed</Button>}
              {a.status !== 'RESOLVED' && <Button size="small" color="success" onClick={() => act(a.id, 'verify', { status: 'RESOLVED' })}>Resolve</Button>}
              {a.published
                ? <Button size="small" color="warning" onClick={() => act(a.id, 'unpublish')}>Unpublish</Button>
                : <Button size="small" variant="contained" onClick={() => act(a.id, 'publish')}>Publish</Button>}
            </Stack>
          </CardContent></Card>
        ))}</Stack>
      ))}
      {tab === 2 && (
        <Box>
          <Card sx={{ mb: 2 }}><CardContent sx={{ display: 'flex', alignItems: 'center', gap: 2, flexWrap: 'wrap' }}>
            <Box sx={{ flexGrow: 1 }}>
              <Typography fontWeight={600}>Automatic news monitoring {news.data && !news.data.enabled && '(disabled)'}</Typography>
              <Typography variant="body2" color="text.secondary">
                Sources: {news.data?.sources.join(', ') ?? '-'} - last run {news.data?.lastRunAt ? fmtDateTime(news.data.lastRunAt) : 'never'}: {news.data?.lastRunSummary}
              </Typography>
            </Box>
            <Button variant="outlined" disabled={news.data?.running} onClick={() => newsAct(api.refreshNews, 'Fetching news in the background')}>
              {news.data?.running ? 'Fetching...' : 'Fetch now'}
            </Button>
          </CardContent></Card>
          {news.isLoading ? <Loading /> : !news.data?.items.length ? <EmptyState title="No new news items to review" /> : (
            <Stack spacing={1.5}>{news.data.items.map((n) => (
              <Card key={n.id}><CardContent>
                <Stack direction="row" spacing={0.75} sx={{ flexWrap: 'wrap', gap: 0.75, mb: 0.5 }}>
                  <Chip size="small" label={n.disease} /><Chip size="small" variant="outlined" label={n.state} />
                  <Chip size="small" variant="outlined" label={n.source === 'GDELT' ? 'GDELT' : 'Google News'} />
                </Stack>
                <MuiLink href={n.url} target="_blank" rel="noopener noreferrer nofollow" fontWeight={600}>{n.title}</MuiLink>
                <Typography variant="caption" color="text.secondary" sx={{ display: 'block' }}>{n.publisher} - {timeAgo(n.publishedAt)}</Typography>
                <Stack direction="row" spacing={1} sx={{ mt: 1 }}>
                  <Button size="small" variant="contained" onClick={() => newsAct(() => api.promoteNews(n.id), 'Draft alert created - review it in the Alerts tab')}>Create draft alert</Button>
                  <Button size="small" color="inherit" onClick={() => newsAct(() => api.dismissNews(n.id), 'Dismissed - hidden from the public feed')}>Dismiss (not relevant)</Button>
                </Stack>
              </CardContent></Card>
            ))}</Stack>
          )}
        </Box>
      )}
      <FormDialog open={!!review} title="Review report" onClose={() => setReview(null)} initial={{ status: review?.status === 'SUBMITTED' ? 'UNDER_REVIEW' : review?.status, notes: review?.reviewerNotes }}
        fields={[{ name: 'status', label: 'Status', type: 'select', required: true, options: ['UNDER_REVIEW', 'SUSPECTED', 'VERIFIED', 'CONFIRMED', 'RESOLVED', 'REJECTED'] },
          { name: 'notes', label: 'Notes (shared with reporter)', type: 'textarea' }]}
        onSubmit={async (v) => { await api.reviewReport(review!.id, v); toast.success('Report updated'); refresh(); }} />
      <FormDialog open={!!edit} title={edit?.alert ? 'Edit alert' : 'Draft alert'} onClose={() => setEdit(null)} fields={alertFields}
        intro={edit?.alert ? undefined : 'New alerts are saved as drafts. Publish them from the Alerts tab.'}
        initial={edit?.alert ? toForm(edit.alert) : edit?.report ? {
          reportId: edit.report.id, title: `${edit.report.suspectedDisease ?? 'Illness'} reported in ${edit.report.city}`,
          diseaseName: edit.report.suspectedDisease, species: [edit.report.animalType], status: 'SUSPECTED', severity: 'MEDIUM',
          city: edit.report.city, state: edit.report.state, symptoms: edit.report.symptoms,
        } : { status: 'SUSPECTED', severity: 'MEDIUM', species: [] }}
        onSubmit={async (v) => {
          const body = { ...toBody(v), reportId: edit?.report?.id ?? edit?.alert?.reportId };
          if (edit?.alert) await api.updateAlert(edit.alert.id, body); else await api.createAlert(body);
          toast.success('Alert saved'); refresh(); setTab(1);
        }} />
    </Box>
  );
}
