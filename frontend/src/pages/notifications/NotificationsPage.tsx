import { Box, Button, Card, List, ListItemButton, ListItemText, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import { timeAgo } from '../../utils/format';

export default function NotificationsPage() {
  const qc = useQueryClient();
  const navigate = useNavigate();
  const q = useQuery({ queryKey: ['notifications'], queryFn: api.notifications });
  const refresh = () => { qc.invalidateQueries({ queryKey: ['notifications'] }); qc.invalidateQueries({ queryKey: ['unread'] }); };

  return (
    <Box>
      <PageHeader title="Notifications" actions={<Button onClick={async () => { await api.markAllRead(); refresh(); }}>Mark all as read</Button>} />
      {q.isLoading ? <Loading /> : !q.data?.content.length ? <EmptyState title="You're all caught up" /> : (
        <Card><List disablePadding>
          {q.data.content.map((n) => (
            <ListItemButton key={n.id} divider sx={{ bgcolor: n.read ? undefined : 'rgba(13,148,136,0.06)' }}
              onClick={async () => { if (!n.read) { await api.markRead(n.id); refresh(); } if (n.link) navigate(n.link); }}>
              <ListItemText primary={<Typography fontWeight={n.read ? 400 : 700}>{n.title}</Typography>}
                secondary={<>{n.message}{n.message ? ' - ' : ''}{timeAgo(n.createdAt)}</>} />
            </ListItemButton>
          ))}
        </List></Card>
      )}
    </Box>
  );
}
