import { Box, Card, CardContent, Skeleton } from '@mui/material';

export function Loading({ rows = 3 }: { rows?: number }) {
  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(3, 1fr)' }, gap: 2 }}>
      {Array.from({ length: rows }).map((_, i) => (
        <Card key={i}><CardContent><Skeleton width="60%" height={28} /><Skeleton /><Skeleton width="80%" /></CardContent></Card>
      ))}
    </Box>
  );
}

export function PageLoader() {
  return <Box sx={{ p: 4 }}><Loading rows={6} /></Box>;
}
