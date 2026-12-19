import { Alert, Snackbar } from '@mui/material';
import { useToast } from '../../store/toast';

export default function Toaster() {
  const { open, message, severity, close } = useToast();
  return (
    <Snackbar open={open} autoHideDuration={4500} onClose={close} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}>
      <Alert onClose={close} severity={severity} variant="filled" sx={{ width: '100%' }}>
        {message}
      </Alert>
    </Snackbar>
  );
}
