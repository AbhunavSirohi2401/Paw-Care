import {
  Box, Button, Chip, CircularProgress, IconButton, InputBase, List, ListItemButton, ListItemText, Paper, Slide, Tooltip,
  Typography, useMediaQuery,
} from '@mui/material';
import { useTheme } from '@mui/material/styles';
import CloseRounded from '@mui/icons-material/CloseRounded';
import RestartAltRounded from '@mui/icons-material/RestartAltRounded';
import SendRounded from '@mui/icons-material/SendRounded';
import SupportAgentOutlined from '@mui/icons-material/SupportAgentOutlined';
import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import { ApiError } from '../../services/http';
import type { AssistantReply } from '../../types';

type Msg = { id: string; from: 'user' | 'bot'; text: string; data?: AssistantReply };

const STORAGE_KEY = 'pawcare-assistant';
const MAX_STORED = 40;
const STARTERS = ['Any dogs for adoption?', 'Vets in Bengaluru', '24x7 emergency hospital', 'Medicine for ticks',
  'Disease alerts near me', 'Puppy vaccination tips'];

const welcome = (): Msg => ({
  id: 'welcome',
  from: 'bot',
  text: "Hi! Ask me anything about what's on PawCare - pets for adoption, vets, clinics, labs, medicines, grooming, "
    + 'disease alerts or pet-care tips. I\'ll find it and take you to the right page.',
  data: { reply: '', items: [], links: [], suggestions: STARTERS },
});

function load(): Msg[] {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY);
    const parsed = raw ? (JSON.parse(raw) as Msg[]) : null;
    return Array.isArray(parsed) && parsed.length ? parsed : [welcome()];
  } catch {
    return [welcome()];
  }
}

let seq = 0;
const nextId = () => `${Date.now()}-${seq++}`;

export default function AssistantPanel({ open, onClose }: { open: boolean; onClose: () => void }) {
  const theme = useTheme();
  const mobile = useMediaQuery(theme.breakpoints.down('sm'));
  const navigate = useNavigate();
  const [msgs, setMsgs] = useState<Msg[]>(load);
  const [input, setInput] = useState('');
  const [busy, setBusy] = useState(false);
  const endRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    try { sessionStorage.setItem(STORAGE_KEY, JSON.stringify(msgs.slice(-MAX_STORED))); } catch { /* storage full or disabled */ }
    endRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
  }, [msgs, busy]);

  useEffect(() => {
    if (open) setTimeout(() => inputRef.current?.focus(), 150);
  }, [open]);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose(); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  const ask = async (text: string) => {
    const q = text.trim().slice(0, 500);
    if (!q || busy) return;
    setInput('');
    setMsgs((m) => [...m, { id: nextId(), from: 'user', text: q }]);
    setBusy(true);
    try {
      const r = await api.assistantChat(q);
      setMsgs((m) => [...m, { id: nextId(), from: 'bot', text: r.reply, data: r }]);
    } catch (e) {
      const text = e instanceof ApiError && e.status === 429 ? e.message
        : 'Sorry, I could not reach PawCare just now. Please check your connection and try again.';
      setMsgs((m) => [...m, { id: nextId(), from: 'bot', text }]);
    } finally {
      setBusy(false);
    }
  };

  const go = (to: string) => {
    navigate(to);
    if (mobile) onClose();
  };

  const reset = () => setMsgs([welcome()]);

  return (
    <Slide direction="up" in={open} mountOnEnter unmountOnExit>
      <Paper elevation={8} role="dialog" aria-label="PawCare assistant"
        sx={{
          position: 'fixed', zIndex: (t) => t.zIndex.drawer + 3, display: 'flex', flexDirection: 'column', overflow: 'hidden',
          ...(mobile
            ? { inset: 0, borderRadius: 0 }
            : { right: 24, bottom: 24, width: 390, height: 'min(600px, calc(100vh - 48px))', borderRadius: 3 }),
        }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.25, px: 2, py: 1.5, bgcolor: 'primary.main', color: 'primary.contrastText' }}>
          <SupportAgentOutlined />
          <Box sx={{ flexGrow: 1, minWidth: 0 }}>
            <Typography fontWeight={700} lineHeight={1.2}>PawCare assistant</Typography>
            <Typography variant="caption" sx={{ opacity: 0.85 }}>Answers from listings on PawCare</Typography>
          </Box>
          <Tooltip title="Start over">
            <IconButton size="small" color="inherit" onClick={reset} aria-label="Start a new chat"><RestartAltRounded fontSize="small" /></IconButton>
          </Tooltip>
          <IconButton size="small" color="inherit" onClick={onClose} aria-label="Close assistant"><CloseRounded /></IconButton>
        </Box>

        <Box role="log" aria-live="polite" sx={{ flexGrow: 1, overflowY: 'auto', px: 1.5, py: 2, bgcolor: '#f8fafc' }}>
          {msgs.map((m) => (m.from === 'user'
            ? (
              <Box key={m.id} sx={{ display: 'flex', justifyContent: 'flex-end', mb: 1.5 }}>
                <Box sx={{ bgcolor: 'primary.main', color: 'primary.contrastText', px: 1.5, py: 1, borderRadius: '14px 14px 4px 14px', maxWidth: '85%' }}>
                  <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>{m.text}</Typography>
                </Box>
              </Box>
            )
            : <BotMessage key={m.id} msg={m} onGo={go} onAsk={ask} disabled={busy} />))}
          {busy && (
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, color: 'text.secondary', px: 1 }}>
              <CircularProgress size={14} /> <Typography variant="body2">Searching PawCare...</Typography>
            </Box>
          )}
          <div ref={endRef} />
        </Box>

        <Box component="form" onSubmit={(e) => { e.preventDefault(); void ask(input); }}
          sx={{ display: 'flex', alignItems: 'center', gap: 1, px: 1.5, py: 1, borderTop: '1px solid #e2e8f0', bgcolor: 'background.paper' }}>
          <InputBase inputRef={inputRef} value={input} onChange={(e) => setInput(e.target.value)} placeholder="Ask about pets, vets, medicines..."
            inputProps={{ maxLength: 500, 'aria-label': 'Your question' }} sx={{ flexGrow: 1, px: 1, py: 0.75, fontSize: 15 }} />
          <IconButton type="submit" color="primary" disabled={!input.trim() || busy} aria-label="Send question"><SendRounded /></IconButton>
        </Box>
        <Typography variant="caption" color="text.secondary" sx={{ px: 2, pb: 1, bgcolor: 'background.paper' }}>
          Not medical advice. In an emergency, contact a vet directly.
        </Typography>
      </Paper>
    </Slide>
  );
}

function BotMessage({ msg, onGo, onAsk, disabled }: { msg: Msg; onGo: (to: string) => void; onAsk: (q: string) => void; disabled: boolean }) {
  const d = msg.data;
  return (
    <Box sx={{ mb: 1.75, maxWidth: '92%' }}>
      <Box sx={{ bgcolor: 'background.paper', border: '1px solid #e2e8f0', px: 1.5, py: 1, borderRadius: '14px 14px 14px 4px' }}>
        <Typography variant="body2" sx={{ whiteSpace: 'pre-wrap' }}>{msg.text}</Typography>
        {!!d?.items.length && (
          <List dense disablePadding sx={{ mt: 1, mx: -0.5 }}>
            {d.items.map((it, i) => (
              <ListItemButton key={`${it.link}-${it.title}-${i}`} onClick={() => onGo(it.link)}
                sx={{ borderRadius: 2, border: '1px solid #e2e8f0', mb: 0.75, alignItems: 'flex-start', gap: 1 }}>
                <ListItemText primary={it.title} secondary={it.subtitle}
                  slotProps={{ primary: { variant: 'body2', fontWeight: 600 }, secondary: { variant: 'caption' } }} />
                {it.badge && <Chip size="small" label={it.badge} sx={{ mt: 0.25, flexShrink: 0 }} />}
              </ListItemButton>
            ))}
          </List>
        )}
        {!!d?.links.length && (
          <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.75, mt: 1 }}>
            {d.links.map((l) => (
              <Button key={l.to + l.label} size="small" variant="outlined" onClick={() => onGo(l.to)} sx={{ textTransform: 'none' }}>{l.label}</Button>
            ))}
          </Box>
        )}
        {d?.note && <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 1 }}>{d.note}</Typography>}
      </Box>
      {!!d?.suggestions.length && (
        <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.75, mt: 1 }}>
          {d.suggestions.map((s) => (
            <Chip key={s} label={s} size="small" variant="outlined" clickable disabled={disabled} onClick={() => onAsk(s)} />
          ))}
        </Box>
      )}
    </Box>
  );
}
