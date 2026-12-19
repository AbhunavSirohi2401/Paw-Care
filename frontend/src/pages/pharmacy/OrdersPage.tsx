import { Box, Button, Card, CardContent, Stack, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import { fmtDateTime, inr } from '../../utils/format';

export default function OrdersPage() {
  const qc = useQueryClient();
  const list = useQuery({ queryKey: ['orders', 'mine'], queryFn: () => api.orders() });
  return (
    <Box>
      <PageHeader title="Medicine orders" actions={<Button component={Link} to="/pharmacy" variant="contained">Shop</Button>} />
      {list.isLoading ? <Loading /> : !list.data?.length ? <EmptyState title="No orders yet" /> : (
        <Stack spacing={1.5}>{list.data.map((o) => (
          <Card key={o.id}><CardContent>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1, flexWrap: 'wrap' }}>
              <Box>
                <Typography fontWeight={600}>{o.pharmacyName} - {inr(o.total)}</Typography>
                <Typography color="text.secondary">{fmtDateTime(o.createdAt)} - {o.items.map((i) => `${i.medicineName} x${i.quantity}`).join(', ')}</Typography>
              </Box>
              <Stack direction="row" spacing={1} alignItems="center">
                <StatusChip status={o.status} />
                {o.status === 'PLACED' && <Button color="error" onClick={async () => { try { await api.orderStatus(o.id, 'CANCELLED'); toast.success('Order cancelled'); qc.invalidateQueries({ queryKey: ['orders'] }); } catch (e) { toast.error(e); } }}>Cancel</Button>}
              </Stack>
            </Box>
          </CardContent></Card>
        ))}</Stack>
      )}
    </Box>
  );
}
