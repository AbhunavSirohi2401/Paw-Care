import { Button, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, TextField } from '@mui/material';
import { useState } from 'react';

export default function ConfirmDialog({ open, title, message, confirmText = 'Confirm', withReason, onClose, onConfirm, danger }: {
  open: boolean; title: string; message?: string; confirmText?: string; withReason?: boolean; danger?: boolean;
  onClose: () => void; onConfirm: (reason?: string) => void;
}) {
  const [reason, setReason] = useState('');
  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="xs">
      <DialogTitle>{title}</DialogTitle>
      <DialogContent>
        {message && <DialogContentText sx={{ mb: withReason ? 2 : 0 }}>{message}</DialogContentText>}
        {withReason && <TextField label="Reason (optional)" value={reason} onChange={(e) => setReason(e.target.value)} multiline minRows={2} />}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Back</Button>
        <Button variant="contained" color={danger ? 'error' : 'primary'} onClick={() => { onConfirm(reason || undefined); setReason(''); }}>
          {confirmText}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
