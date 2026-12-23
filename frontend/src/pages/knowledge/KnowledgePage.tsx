import { Box, Button, Card, CardActionArea, CardContent, Chip, Dialog, DialogContent, DialogTitle, ToggleButton, ToggleButtonGroup, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import type { Article } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { fmtDate, label } from '../../utils/format';

const CATEGORIES = ['NUTRITION', 'VACCINATION', 'PREVENTIVE_CARE', 'HEALTH_CONDITIONS', 'TRAINING', 'GROOMING', 'FIRST_AID', 'BEHAVIOUR', 'RESPONSIBLE_OWNERSHIP'];

export default function KnowledgePage() {
  const qc = useQueryClient();
  const { user, hasRole } = useAuth();
  const [cat, setCat] = useState('');
  const [open, setOpen] = useState<Article | null>(null);
  const [params, setParams] = useSearchParams();
  const articleId = params.get('article');
  // Deep link from the assistant: /knowledge?article=<id> opens that guide.
  useEffect(() => {
    if (!articleId) return;
    let live = true;
    api.article(articleId).then((a) => { if (live) setOpen(a); }).catch(() => { if (live) setParams({}, { replace: true }); });
    return () => { live = false; };
  }, [articleId, setParams]);
  const close = () => {
    setOpen(null);
    if (articleId) setParams({}, { replace: true });
  };
  const [write, setWrite] = useState(false);
  const q = useQuery({ queryKey: ['articles', cat], queryFn: () => api.articles(cat || undefined) });
  const canWrite = !!user && (hasRole('DOCTOR') || hasRole('ADMIN'));

  return (
    <Box>
      <PageHeader title="Knowledge centre" subtitle="Pet care guides written by verified veterinarians. General guidance only - consult your vet for your pet."
        actions={canWrite && <Button variant="contained" onClick={() => setWrite(true)}>Write article</Button>} />
      <ToggleButtonGroup exclusive size="small" color="primary" value={cat} onChange={(_, v) => setCat(v ?? '')} sx={{ mb: 2, flexWrap: 'wrap' }}>
        <ToggleButton value="">All</ToggleButton>
        {CATEGORIES.map((c) => <ToggleButton key={c} value={c}>{label(c)}</ToggleButton>)}
      </ToggleButtonGroup>
      {q.isLoading ? <Loading /> : !q.data?.length ? <EmptyState title="No articles in this category yet" /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr', lg: '1fr 1fr 1fr' }, gap: 2 }}>
          {q.data.map((a) => (
            <Card key={a.id}><CardActionArea onClick={() => setOpen(a)} sx={{ height: '100%' }}><CardContent>
              <Chip size="small" label={label(a.category)} sx={{ mb: 1 }} />
              <Typography variant="h6">{a.title}</Typography>
              <Typography color="text.secondary" sx={{ mt: 0.5 }}>{a.summary}</Typography>
              <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 1 }}>{a.authorName} - {fmtDate(a.createdAt)}</Typography>
            </CardContent></CardActionArea></Card>
          ))}
        </Box>
      )}
      <Dialog open={!!open} onClose={close} fullWidth maxWidth="md">
        <DialogTitle>{open?.title}</DialogTitle>
        <DialogContent>
          <Typography variant="caption" color="text.secondary">{open?.authorName} - {fmtDate(open?.createdAt)}</Typography>
          <Typography sx={{ whiteSpace: 'pre-line', mt: 2 }}>{open?.body}</Typography>
        </DialogContent>
      </Dialog>
      <FormDialog open={write} title="Write an article" onClose={() => setWrite(false)} submitText="Publish"
        fields={[{ name: 'title', label: 'Title', required: true, full: true }, { name: 'category', label: 'Category', type: 'select', required: true, options: CATEGORIES },
          { name: 'summary', label: 'Summary', type: 'textarea' }, { name: 'body', label: 'Article', type: 'textarea', required: true }]}
        onSubmit={async (v) => { await api.createArticle(v); toast.success('Article published'); qc.invalidateQueries({ queryKey: ['articles'] }); }} />
    </Box>
  );
}
