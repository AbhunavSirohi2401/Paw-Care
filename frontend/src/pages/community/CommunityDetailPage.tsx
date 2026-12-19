import { Box, Button, Card, CardContent, Checkbox, FormControlLabel, Stack, TextField } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import { Loading, PageLoader } from '../../components/common/Loading';
import PostCard from './PostCard';

export default function CommunityDetailPage() {
  const { id = '' } = useParams();
  const qc = useQueryClient();
  const { user, hasRole } = useAuth();
  const [text, setText] = useState('');
  const [edu, setEdu] = useState(false);
  const c = useQuery({ queryKey: ['community', id], queryFn: () => api.community(id) });
  const posts = useQuery({ queryKey: ['posts', id], queryFn: () => api.communityPosts(id) });
  if (c.isLoading) return <PageLoader />;
  const joined = c.data?.joined;
  const refresh = () => { qc.invalidateQueries({ queryKey: ['community', id] }); qc.invalidateQueries({ queryKey: ['posts', id] }); qc.invalidateQueries({ queryKey: ['communities'] }); };

  return (
    <Box>
      <PageHeader title={c.data?.community.name ?? ''} subtitle={`${c.data?.community.description ?? ''} - ${c.data?.community.memberCount} members`}
        actions={user && <Button variant={joined ? 'outlined' : 'contained'} onClick={async () => { await api.joinCommunity(id); refresh(); }}>{joined ? 'Leave' : 'Join'}</Button>} />
      {joined && (
        <Card sx={{ mb: 2 }}><CardContent>
          <TextField placeholder="Share a tip, story or question..." multiline minRows={2} value={text} onChange={(e) => setText(e.target.value)} />
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mt: 1 }}>
            {(hasRole('DOCTOR') || hasRole('ORG_MANAGER') || hasRole('ADMIN'))
              ? <FormControlLabel control={<Checkbox checked={edu} onChange={(e) => setEdu(e.target.checked)} />} label="Educational post (verified professionals)" /> : <span />}
            <Button variant="contained" disabled={!text.trim()} onClick={async () => {
              try { await api.createPost(id, { content: text, educational: edu }); setText(''); setEdu(false); refresh(); } catch (e) { toast.error(e); }
            }}>Post</Button>
          </Box>
        </CardContent></Card>
      )}
      {posts.isLoading ? <Loading /> : !posts.data?.length ? <EmptyState title="No posts yet" description={joined ? 'Be the first to post.' : 'Join to start the conversation.'} /> : (
        <Stack spacing={2}>{posts.data.map((v) => <PostCard key={v.post.id} view={v} />)}</Stack>
      )}
    </Box>
  );
}
