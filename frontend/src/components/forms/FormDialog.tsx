import {
  Alert, Box, Button, Checkbox, Chip, Dialog, DialogActions, DialogContent, DialogTitle, FormControlLabel, MenuItem, TextField,
} from '@mui/material';
import { useEffect, useState } from 'react';
import { ApiError } from '../../services/http';
import { label as nice } from '../../utils/format';

export type Field = {
  name: string;
  label: string;
  type?: 'text' | 'number' | 'select' | 'multiselect' | 'date' | 'datetime' | 'textarea' | 'checkbox' | 'email' | 'tel' | 'password';
  options?: (string | { value: string; label: string })[];
  required?: boolean;
  helper?: string;
  full?: boolean;
  min?: number;
};

type Values = Record<string, unknown>;

/** Config-driven form dialog used by most create / edit screens. */
export default function FormDialog({ open, title, fields, initial, submitText = 'Save', onClose, onSubmit, intro }: {
  open: boolean; title: string; fields: Field[]; initial?: Values; submitText?: string; intro?: string;
  onClose: () => void; onSubmit: (values: Values) => Promise<unknown>;
}) {
  const [values, setValues] = useState<Values>({});
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (open) {
      const v: Values = {};
      fields.forEach((f) => {
        v[f.name] = initial?.[f.name] ?? (f.type === 'checkbox' ? false : f.type === 'multiselect' ? [] : '');
      });
      setValues(v);
      setErrors({});
      setFormError('');
    }
  }, [open]); // eslint-disable-line react-hooks/exhaustive-deps

  const set = (name: string, v: unknown) => setValues((s) => ({ ...s, [name]: v }));

  const submit = async () => {
    const errs: Record<string, string> = {};
    fields.forEach((f) => {
      const v = values[f.name];
      if (f.required && (v === '' || v === undefined || v === null || (Array.isArray(v) && v.length === 0))) errs[f.name] = 'Required';
    });
    setErrors(errs);
    if (Object.keys(errs).length) return;
    const out: Values = {};
    fields.forEach((f) => {
      let v = values[f.name];
      if (v === '') v = null;
      if (f.type === 'number' && v !== null && v !== undefined) v = Number(v);
      if (f.type === 'datetime' && v) v = new Date(String(v)).toISOString();
      out[f.name] = v;
    });
    setBusy(true);
    setFormError('');
    try {
      await onSubmit(out);
      onClose();
    } catch (e) {
      if (e instanceof ApiError && e.fieldErrors) setErrors(e.fieldErrors);
      setFormError(e instanceof Error ? e.message : 'Something went wrong');
    } finally {
      setBusy(false);
    }
  };

  return (
    <Dialog open={open} onClose={busy ? undefined : onClose} fullWidth maxWidth="sm">
      <DialogTitle>{title}</DialogTitle>
      <DialogContent dividers>
        {intro && <Alert severity="info" sx={{ mb: 2 }}>{intro}</Alert>}
        {formError && <Alert severity="error" sx={{ mb: 2 }}>{formError}</Alert>}
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
          {fields.map((f) => {
            const full = f.full || f.type === 'textarea' || f.type === 'multiselect';
            const common = {
              label: f.label + (f.required ? ' *' : ''),
              error: !!errors[f.name],
              helperText: errors[f.name] || f.helper,
              sx: full ? { gridColumn: '1 / -1' } : undefined,
            };
            const opts = (f.options ?? []).map((o) => (typeof o === 'string' ? { value: o, label: nice(o) } : o));
            if (f.type === 'checkbox') {
              return (
                <FormControlLabel key={f.name} sx={{ gridColumn: '1 / -1' }} label={f.label}
                  control={<Checkbox checked={!!values[f.name]} onChange={(e) => set(f.name, e.target.checked)} />} />
              );
            }
            if (f.type === 'select' || f.type === 'multiselect') {
              const multi = f.type === 'multiselect';
              return (
                <TextField key={f.name} select {...common} value={values[f.name] ?? (multi ? [] : '')}
                  onChange={(e) => set(f.name, e.target.value)}
                  slotProps={{ select: { multiple: multi, renderValue: multi ? (sel) => (
                    <Box sx={{ display: 'flex', gap: 0.5, flexWrap: 'wrap' }}>{(sel as string[]).map((s) => <Chip key={s} size="small" label={nice(s)} />)}</Box>
                  ) : undefined } }}>
                  {!f.required && !multi && <MenuItem value=""><em>None</em></MenuItem>}
                  {opts.map((o) => <MenuItem key={o.value} value={o.value}>{o.label}</MenuItem>)}
                </TextField>
              );
            }
            const type = f.type === 'datetime' ? 'datetime-local' : f.type === 'textarea' ? 'text' : f.type ?? 'text';
            return (
              <TextField key={f.name} {...common} type={type} value={values[f.name] ?? ''} multiline={f.type === 'textarea'}
                minRows={f.type === 'textarea' ? 3 : undefined} onChange={(e) => set(f.name, e.target.value)}
                slotProps={{ inputLabel: ['date', 'datetime'].includes(f.type ?? '') ? { shrink: true } : undefined,
                  htmlInput: f.type === 'number' ? { min: f.min ?? 0, step: 'any' } : undefined }} />
            );
          })}
        </Box>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={busy}>Cancel</Button>
        <Button variant="contained" onClick={submit} disabled={busy}>{busy ? 'Saving...' : submitText}</Button>
      </DialogActions>
    </Dialog>
  );
}
