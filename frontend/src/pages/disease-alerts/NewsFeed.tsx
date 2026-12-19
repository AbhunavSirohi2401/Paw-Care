import { Alert, Box, Card, CardContent, Chip, Link as MuiLink, Stack, Typography } from '@mui/material';
import OpenInNew from '@mui/icons-material/OpenInNew';
import { useQuery } from '@tanstack/react-query';
import { api } from '../../services/api';
import { Loading } from '../../components/common/Loading';
import { label, timeAgo } from '../../utils/format';

/** Automatically collected headlines. Always labelled as unverified and kept apart from reviewed alerts. */
export default function NewsFeed({ state }: { state: string }) {
  const q = useQuery({ queryKey: ['disease-news', state], queryFn: () => api.diseaseNews(state || undefined), refetchInterval: 10 * 60_000 });
  return (
    <Box sx={{ mt: 4 }}>
      <Typography variant="h6">In the news - not verified by PawCare</Typography>
      <Alert severity="warning" variant="outlined" sx={{ my: 1.5, bgcolor: '#fff' }}>
        Headlines collected automatically from public news feeds (last 14 days) that mention an animal disease and an Indian state.
        PawCare has <b>not checked</b> these reports. Read the original article and follow official advisories.
      </Alert>
      {q.isLoading ? <Loading rows={2} /> : !q.data?.length ? (
        <Typography color="text.secondary">No recent news reports{state ? ` for "${state}"` : ''}.</Typography>
      ) : (
        <Card><CardContent sx={{ py: 1 }}>
          {q.data.map((n) => (
            <Box key={n.id} sx={{ py: 1.25, borderBottom: '1px solid #f1f5f9', '&:last-child': { borderBottom: 0 } }}>
              <Stack direction="row" spacing={0.75} sx={{ flexWrap: 'wrap', gap: 0.75, mb: 0.5 }}>
                <Chip size="small" label="News - unverified" color="default" variant="outlined" />
                <Chip size="small" label={n.disease} />
                <Chip size="small" variant="outlined" label={n.state} />
                {n.status === 'PROMOTED' && <Chip size="small" color="info" label="Under PawCare review" />}
              </Stack>
              <MuiLink href={n.url} target="_blank" rel="noopener noreferrer nofollow" underline="hover" sx={{ fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
                {n.title} <OpenInNew sx={{ fontSize: 14 }} />
              </MuiLink>
              <Typography variant="caption" color="text.secondary" sx={{ display: 'block' }}>
                {n.publisher ?? 'News'} - {timeAgo(n.publishedAt)} - species: {n.species.map(label).join(', ')}
              </Typography>
            </Box>
          ))}
        </CardContent></Card>
      )}
      <Card variant="outlined" sx={{ mt: 2 }}><CardContent>
        <Typography fontWeight={600}>Livestock disease risk forecast (India)</Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
          ICAR-NIVEDI publishes monthly NADRES v2 bulletins forecasting livestock disease risk by state about two months ahead.
          These are risk predictions, not confirmed outbreaks.
        </Typography>
        <MuiLink href="https://nivedi.res.in/Nadres_v2/" target="_blank" rel="noopener noreferrer" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, mt: 1 }}>
          Open NADRES v2 (ICAR-NIVEDI) <OpenInNew sx={{ fontSize: 14 }} />
        </MuiLink>
      </CardContent></Card>
    </Box>
  );
}
