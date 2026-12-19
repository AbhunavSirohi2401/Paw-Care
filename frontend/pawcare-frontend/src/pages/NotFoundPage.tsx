import { Button } from '@mui/material';
import { Link } from 'react-router-dom';
import EmptyState from '../components/common/EmptyState';

export default function NotFoundPage() {
  return <EmptyState title="Page not found" description="The page you are looking for does not exist." action={<Button component={Link} to="/" variant="contained">Go home</Button>} />;
}
