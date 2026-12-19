import { Avatar, Box, Button, Card, CardContent, Chip, Collapse, TextField, Typography } from '@mui/material';
import ThumbUp from '@mui/icons-material/ThumbUp';
import ThumbUpOutlined from '@mui/icons-material/ThumbUpOutlined';
import ChatBubbleOutline from '@mui/icons-material/ChatBubbleOutline';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import type { PostView } from '../../types';
import { timeAgo } from '../../utils/format';

export default function PostCard({ view }: { view: PostView }) {
  const user = useAuth((s) => s.user);
  const [liked, setLiked] = useState(view.liked);
  const [likes, setLikes] = useState(view.post.likeCount);
  const [count, setCount] = useState(view.post.commentCount);
  const [open, setOpen] = useState(false);
  const [text, setText] = useState('');
  const p = view.post;
  const comments = useQuery({ queryKey: ['comments', p.id], queryFn: () => api.comments(p.id), enabled: open });

  const like = async () => {
    if (!user) return toast.info('Log in to like posts');
    const r = await api.likePost(p.id);
    setLiked(r.liked);
    setLikes(r.likeCount);
  };
  const comment = async () => {
    if (!text.trim()) return;
    try { await api.addComment(p.id, text); setText(''); setCount((c) => c + 1); comments.refetch(); } catch (e) { toast.error(e); }
  };

  return (
    <Card>
      <CardContent>
        <Box sx={{ display: 'flex', gap: 1.5, alignItems: 'center' }}>
          <Avatar sx={{ bgcolor: 'secondary.main' }}>{p.authorName.charAt(0)}</Avatar>
          <Box sx={{ flexGrow: 1 }}>
            <Typography fontWeight={600}>{p.authorName}</Typography>
            <Typography variant="caption" color="text.secondary">
              {view.communityName && <Link to={`/community/${p.communityId}`}>{view.communityName}</Link>} {view.communityName && '- '}{timeAgo(p.createdAt)}
            </Typography>
          </Box>
          {p.educational && <Chip size="small" color="success" label="Verified educational" />}
        </Box>
        <Typography sx={{ mt: 1.5, whiteSpace: 'pre-line' }}>{p.content}</Typography>
        <Box sx={{ display: 'flex', gap: 1, mt: 1 }}>
          <Button size="small" startIcon={liked ? <ThumbUp /> : <ThumbUpOutlined />} onClick={like}>{likes}</Button>
          <Button size="small" startIcon={<ChatBubbleOutline />} onClick={() => setOpen(!open)}>{count}</Button>
          {user && <Button size="small" color="inherit" sx={{ ml: 'auto', color: 'text.secondary' }}
            onClick={async () => toast.success((await api.reportPost(p.id)).message)}>Report</Button>}
        </Box>
        <Collapse in={open}>
          <Box sx={{ mt: 1, pl: 1, borderLeft: '2px solid #e2e8f0' }}>
            {comments.data?.map((c) => (
              <Box key={c.id} sx={{ mb: 1 }}>
                <Typography variant="body2"><b>{c.authorName}</b> <Typography component="span" variant="caption" color="text.secondary">{timeAgo(c.createdAt)}</Typography></Typography>
                <Typography variant="body2">{c.content}</Typography>
              </Box>
            ))}
            {user && (
              <Box sx={{ display: 'flex', gap: 1 }}>
                <TextField placeholder="Write a comment" value={text} onChange={(e) => setText(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && comment()} />
                <Button onClick={comment}>Post</Button>
              </Box>
            )}
          </Box>
        </Collapse>
      </CardContent>
    </Card>
  );
}
