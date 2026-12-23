import { Fab, Tooltip } from '@mui/material';
import SupportAgentOutlined from '@mui/icons-material/SupportAgentOutlined';
import { lazy, Suspense, useState } from 'react';
import { usePublicConfig } from '../../hooks/usePublicConfig';

// The chat panel is loaded only when someone opens it, so it adds nothing to the first page load.
const AssistantPanel = lazy(() => import('./AssistantPanel'));

export default function AssistantLauncher() {
  const { assistantEnabled } = usePublicConfig();
  const [open, setOpen] = useState(false);
  const [loaded, setLoaded] = useState(false);
  if (!assistantEnabled) return null;

  return (
    <>
      {!open && (
        <Tooltip title="Ask PawCare" placement="left">
          <Fab color="primary" aria-label="Open PawCare assistant" onClick={() => { setLoaded(true); setOpen(true); }}
            onMouseEnter={() => setLoaded(true)}
            sx={{ position: 'fixed', right: { xs: 16, sm: 24 }, bottom: { xs: 16, sm: 24 }, zIndex: (t) => t.zIndex.drawer + 2 }}>
            <SupportAgentOutlined />
          </Fab>
        </Tooltip>
      )}
      {loaded && (
        <Suspense fallback={null}>
          <AssistantPanel open={open} onClose={() => setOpen(false)} />
        </Suspense>
      )}
    </>
  );
}
