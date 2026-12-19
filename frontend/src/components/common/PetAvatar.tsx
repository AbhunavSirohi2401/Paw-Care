import { Avatar } from '@mui/material';
import Pets from '@mui/icons-material/Pets';
import Flutter from '@mui/icons-material/FlutterDash';
import SetMeal from '@mui/icons-material/SetMeal';
import CrueltyFree from '@mui/icons-material/CrueltyFree';
import Agriculture from '@mui/icons-material/Agriculture';

const COLORS: Record<string, string> = {
  DOG: '#f59e0b', CAT: '#8b5cf6', BIRD: '#10b981', RABBIT: '#ec4899', FISH: '#0ea5e9', HAMSTER: '#f97316',
  GUINEA_PIG: '#a16207', TURTLE: '#65a30d', HORSE: '#78350f', COW: '#475569', GOAT: '#57534e',
};

export default function PetAvatar({ type, size = 44 }: { type?: string; size?: number }) {
  const t = type ?? 'OTHER';
  const icon = t === 'BIRD' ? <Flutter /> : t === 'FISH' ? <SetMeal /> : t === 'RABBIT' ? <CrueltyFree />
    : ['COW', 'GOAT', 'HORSE'].includes(t) ? <Agriculture /> : <Pets />;
  return <Avatar sx={{ bgcolor: COLORS[t] ?? '#0f766e', width: size, height: size }}>{icon}</Avatar>;
}
