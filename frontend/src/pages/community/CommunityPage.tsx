import { Box, Button, Card, CardActionArea, CardContent, Stack, Tab, Tabs, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import PostCard from './PostCard';

export default function CommunityPage() {
  const qc = useQueryClient();
  const navigate = useNavigate();
  const user = useAuth((s) => s.user);
  const [tab, setTab] = useState(user ? 0 : 1);
  const [create, setCreate] = useState(false);
  const list = useQuery({ queryKey: ['communities'], queryFn: () => api.communities() });
  const feed = useQuery({ queryKey: ['feed'], queryFn: api.feed, enabled: !!user });

  const join = async (id: string) => {
    if (!user) return navigate('/login?next=/community');
    const r = await api.joinCommunity(id);
    toast.success(r.joined ? 'Joined' : 'Left community');
    qc.invalidateQueries({ queryKey: ['communities'] });
    qc.invalidateQueries({ queryKey: ['feed'] });
  };

  return (
    <Box>
      <PageHeader title="Communities" subtitle="Clubs and groups for pet parents, rescuers and vets."
        actions={user && <Button variant="contained" onClick={() => setCreate(true)}>Create community</Button>} />
      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}>
        <Tab label="My feed" disabled={!user} /><Tab label="All communities" />
      </Tabs>
      {tab === 0 && (feed.isLoading ? <Loading /> : !feed.data?.length ? (
        <EmptyState title="Your feed is empty" description="Join a community to see posts here." action={<Button onClick={() => setTab(1)}>Browse communities</Button>} />
      ) : <Stack spacing={2}>{feed.data.map((v) => <PostCard key={v.post.id} view={v} />)}</Stack>)}
      {tab === 1 && (list.isLoading ? <Loading /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
          {list.data?.map(({ community: c, joined }) => (
            <Card key={c.id} sx={{ display: 'flex', flexDirection: 'column' }}>
              <CardActionArea component={Link} to={`/community/${c.id}`} sx={{ flexGrow: 1 }}><CardContent>
                <Typography variant="h6">{c.name}</Typography>
                <Typography color="text.secondary">{c.description}</Typography>
                <Typography variant="body2" sx={{ mt: 1 }}>{c.memberCount} members</Typography>
              </CardContent></CardActionArea>
              <Box sx={{ px: 2, pb: 2 }}><Button variant={joined ? 'outlined' : 'contained'} onClick={() => join(c.id)}>{joined ? 'Leave' : 'Join'}</Button></Box>
            </Card>
          ))}
        </Box>
      ))}
      <FormDialog open={create} title="Create a community" onClose={() => setCreate(false)}
        fields={[{ name: 'name', label: 'Name', required: true, full: true }, { name: 'category', label: 'Category', type: 'select', options: ['DOGS', 'CATS', 'BIRDS', 'BREED', 'RESCUE', 'LOCAL', 'EDUCATION', 'OTHER'] },
          { name: 'description', label: 'Description', type: 'textarea' }]}
        onSubmit={async (v) => { const c = await api.createCommunity(v); qc.invalidateQueries({ queryKey: ['communities'] }); navigate(`/community/${c.id}`); }} />
    </Box>
  );
}
