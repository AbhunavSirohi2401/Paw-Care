import { Box, Card, CardActionArea, CardContent, Chip, Stack, Typography } from '@mui/material';
import Star from '@mui/icons-material/Star';
import { Link } from 'react-router-dom';
import type { Organization } from '../../types';

export default function OrgCard({ o }: { o: Organization }) {
  return (
    <Card>
      <CardActionArea component={Link} to={`/organizations/${o.id}`} sx={{ height: '100%' }}>
        <CardContent>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1 }}>
            <Typography variant="h6">{o.name}</Typography>
            {o.ratingCount > 0 && <Chip size="small" icon={<Star sx={{ fontSize: 16 }} />} label={Number(o.rating).toFixed(1)} color="success" variant="outlined" />}
          </Box>
          <Typography color="text.secondary">{o.address ?? o.city}</Typography>
          <Typography variant="body2" sx={{ mt: 0.5 }}>{o.openingHours}</Typography>
          <Stack direction="row" sx={{ mt: 1, flexWrap: 'wrap', gap: 0.5 }}>
            {o.emergencyServices && <Chip size="small" color="error" label="24x7 Emergency" />}
            {o.homeService && <Chip size="small" color="info" label="Home service" />}
            {o.onlineConsultation && <Chip size="small" label="Online" />}
            {o.facilities.slice(0, 4).map((f) => <Chip key={f} size="small" variant="outlined" label={f} />)}
          </Stack>
        </CardContent>
      </CardActionArea>
    </Card>
  );
}
