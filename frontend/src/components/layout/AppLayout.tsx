import {
  AppBar, Avatar, Badge, Box, Button, Divider, Drawer, IconButton, List, ListItemButton, ListItemIcon, ListItemText,
  ListSubheader, Menu, MenuItem, Toolbar, Tooltip, Typography, useMediaQuery,
} from '@mui/material';
import { useTheme } from '@mui/material/styles';
import MenuIcon from '@mui/icons-material/Menu';
import Pets from '@mui/icons-material/Pets';
import NotificationsOutlined from '@mui/icons-material/NotificationsOutlined';
import HomeOutlined from '@mui/icons-material/HomeOutlined';
import DashboardOutlined from '@mui/icons-material/DashboardOutlined';
import MedicalServicesOutlined from '@mui/icons-material/MedicalServicesOutlined';
import LocalHospitalOutlined from '@mui/icons-material/LocalHospitalOutlined';
import ScienceOutlined from '@mui/icons-material/ScienceOutlined';
import LocalPharmacyOutlined from '@mui/icons-material/LocalPharmacyOutlined';
import ContentCutOutlined from '@mui/icons-material/ContentCutOutlined';
import EventOutlined from '@mui/icons-material/EventOutlined';
import BiotechOutlined from '@mui/icons-material/BiotechOutlined';
import ShoppingBagOutlined from '@mui/icons-material/ShoppingBagOutlined';
import VolunteerActivismOutlined from '@mui/icons-material/VolunteerActivismOutlined';
import TravelExploreOutlined from '@mui/icons-material/TravelExploreOutlined';
import StorefrontOutlined from '@mui/icons-material/StorefrontOutlined';
import GroupsOutlined from '@mui/icons-material/GroupsOutlined';
import CampaignOutlined from '@mui/icons-material/CampaignOutlined';
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined';
import CalendarMonthOutlined from '@mui/icons-material/CalendarMonthOutlined';
import BadgeOutlined from '@mui/icons-material/BadgeOutlined';
import ApartmentOutlined from '@mui/icons-material/ApartmentOutlined';
import SellOutlined from '@mui/icons-material/SellOutlined';
import GppMaybeOutlined from '@mui/icons-material/GppMaybeOutlined';
import AdminPanelSettingsOutlined from '@mui/icons-material/AdminPanelSettingsOutlined';
import { useQuery } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import type { Role } from '../../types';
import AssistantLauncher from '../assistant/AssistantLauncher';

type NavItem = { to: string; label: string; icon: ReactNode; auth?: boolean; roles?: Role[] };
const SECTIONS: { title: string; items: NavItem[] }[] = [
  { title: '', items: [
    { to: '/', label: 'Home', icon: <HomeOutlined /> },
    { to: '/dashboard', label: 'Dashboard', icon: <DashboardOutlined />, auth: true },
  ] },
  { title: 'Pet care', items: [
    { to: '/doctors', label: 'Find a Vet', icon: <MedicalServicesOutlined /> },
    { to: '/hospitals', label: 'Hospitals & Clinics', icon: <LocalHospitalOutlined /> },
    { to: '/labs', label: 'Labs & Diagnostics', icon: <ScienceOutlined /> },
    { to: '/pharmacy', label: 'Pharmacy', icon: <LocalPharmacyOutlined /> },
    { to: '/services', label: 'Grooming & Boarding', icon: <ContentCutOutlined /> },
  ] },
  { title: 'My pets', items: [
    { to: '/pets', label: 'My Pets', icon: <Pets />, auth: true },
    { to: '/appointments', label: 'Appointments', icon: <EventOutlined />, auth: true },
    { to: '/labs/bookings', label: 'Lab Bookings', icon: <BiotechOutlined />, auth: true },
    { to: '/pharmacy/orders', label: 'Medicine Orders', icon: <ShoppingBagOutlined />, auth: true },
  ] },
  { title: 'Community & welfare', items: [
    { to: '/adoption', label: 'Adopt & Foster', icon: <VolunteerActivismOutlined /> },
    { to: '/lost-found', label: 'Lost & Found', icon: <TravelExploreOutlined /> },
    { to: '/marketplace', label: 'Marketplace', icon: <StorefrontOutlined /> },
    { to: '/community', label: 'Communities', icon: <GroupsOutlined /> },
    { to: '/disease-alerts', label: 'Health Alerts', icon: <CampaignOutlined /> },
    { to: '/knowledge', label: 'Knowledge Centre', icon: <MenuBookOutlined /> },
  ] },
  { title: 'Workspace', items: [
    { to: '/doctor/appointments', label: 'Doctor Appointments', icon: <CalendarMonthOutlined />, roles: ['DOCTOR'] },
    { to: '/doctor/profile', label: 'Doctor Profile & Hours', icon: <BadgeOutlined />, roles: ['DOCTOR'] },
    { to: '/organization', label: 'My Organization', icon: <ApartmentOutlined />, roles: ['ORG_MANAGER'] },
    { to: '/marketplace/mine', label: 'My Listings', icon: <SellOutlined />, roles: ['SELLER'] },
    { to: '/disease-alerts/manage', label: 'Alert Desk', icon: <GppMaybeOutlined />, roles: ['DISEASE_MANAGER'] },
    { to: '/admin', label: 'Admin', icon: <AdminPanelSettingsOutlined />, roles: ['ADMIN'] },
  ] },
];

const DRAWER = 248;

export default function AppLayout() {
  const theme = useTheme();
  const desktop = useMediaQuery(theme.breakpoints.up('md'));
  const [mobileOpen, setMobileOpen] = useState(false);
  const [anchor, setAnchor] = useState<HTMLElement | null>(null);
  const { user, refreshToken, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  const unread = useQuery({ queryKey: ['unread'], queryFn: api.unreadCount, enabled: !!user, refetchInterval: 60_000 });

  const visible = (i: NavItem) => {
    if (i.roles) return !!user && (i.roles.some((r) => user.roles.includes(r)) || (user.roles.includes('ADMIN') && i.to === '/admin'));
    if (i.auth) return !!user;
    return true;
  };
  const isActive = (to: string) => (to === '/' ? location.pathname === '/' : location.pathname === to || location.pathname.startsWith(to + '/'));

  const doLogout = async () => {
    setAnchor(null);
    if (refreshToken) api.logout(refreshToken).catch(() => undefined);
    logout();
    navigate('/');
  };

  const drawer = (
    <Box sx={{ overflowY: 'auto', py: 1 }}>
      {SECTIONS.map((s) => {
        const items = s.items.filter(visible);
        if (!items.length) return null;
        return (
          <List key={s.title || 'main'} dense subheader={s.title ? <ListSubheader sx={{ lineHeight: '32px', bgcolor: 'transparent' }}>{s.title}</ListSubheader> : undefined}>
            {items.map((i) => {
              // Pick the most specific active item so '/labs' isn't highlighted on '/labs/bookings'.
              const active = isActive(i.to) && !SECTIONS.flatMap((x) => x.items).some((o) => o.to !== i.to && o.to.startsWith(i.to + '/') && isActive(o.to));
              return (
                <ListItemButton key={i.to} component={Link} to={i.to} selected={active} onClick={() => setMobileOpen(false)}
                  sx={{ mx: 1, borderRadius: 2, '&.Mui-selected': { bgcolor: 'rgba(15,118,110,0.1)', color: 'primary.dark' } }}>
                  <ListItemIcon sx={{ minWidth: 36, color: active ? 'primary.main' : 'text.secondary' }}>{i.icon}</ListItemIcon>
                  <ListItemText primary={i.label} />
                </ListItemButton>
              );
            })}
          </List>
        );
      })}
    </Box>
  );

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh' }}>
      <AppBar position="fixed" elevation={0} sx={{ zIndex: (t) => t.zIndex.drawer + 1, borderBottom: '1px solid #e2e8f0' }}>
        <Toolbar sx={{ gap: 1 }}>
          {!desktop && <IconButton edge="start" onClick={() => setMobileOpen(true)} aria-label="Open menu"><MenuIcon /></IconButton>}
          <Box component={Link} to="/" sx={{ display: 'flex', alignItems: 'center', gap: 1, textDecoration: 'none', color: 'inherit', flexGrow: 1 }}>
            <Avatar sx={{ bgcolor: 'primary.main', width: 34, height: 34 }}><Pets fontSize="small" /></Avatar>
            <Box>
              <Typography fontWeight={800} lineHeight={1.1} color="primary.dark">PawCare</Typography>
              <Typography variant="caption" color="text.secondary" sx={{ display: { xs: 'none', sm: 'block' }, lineHeight: 1 }}>One Platform for Every Paw</Typography>
            </Box>
          </Box>
          {user ? (
            <>
              <Tooltip title="Notifications">
                <IconButton component={Link} to="/notifications" aria-label="Notifications">
                  <Badge color="error" badgeContent={unread.data?.count ?? 0} max={99}><NotificationsOutlined /></Badge>
                </IconButton>
              </Tooltip>
              <IconButton onClick={(e) => setAnchor(e.currentTarget)} aria-label="Account menu">
                <Avatar sx={{ width: 34, height: 34, bgcolor: 'secondary.main', fontSize: 15 }}>{user.fullName.charAt(0)}</Avatar>
              </IconButton>
              <Menu anchorEl={anchor} open={!!anchor} onClose={() => setAnchor(null)}>
                <Box sx={{ px: 2, py: 1 }}>
                  <Typography fontWeight={600}>{user.fullName}</Typography>
                  <Typography variant="body2" color="text.secondary">{user.email}</Typography>
                </Box>
                <Divider />
                <MenuItem component={Link} to="/profile" onClick={() => setAnchor(null)}>Profile & settings</MenuItem>
                <MenuItem onClick={doLogout}>Log out</MenuItem>
              </Menu>
            </>
          ) : (
            <>
              <Button component={Link} to="/login">Log in</Button>
              <Button component={Link} to="/register" variant="contained">Sign up</Button>
            </>
          )}
        </Toolbar>
      </AppBar>
      <Box component="nav" sx={{ width: { md: DRAWER }, flexShrink: { md: 0 } }}>
        <Drawer variant={desktop ? 'permanent' : 'temporary'} open={desktop || mobileOpen} onClose={() => setMobileOpen(false)}
          ModalProps={{ keepMounted: true }}
          sx={{ '& .MuiDrawer-paper': { width: DRAWER, boxSizing: 'border-box', borderRight: '1px solid #e2e8f0' } }}>
          <Toolbar />
          {drawer}
        </Drawer>
      </Box>
      <Box component="main" sx={{ flexGrow: 1, minWidth: 0, p: { xs: 2, sm: 3 }, maxWidth: 1280, mx: 'auto', width: '100%' }}>
        <Toolbar />
        <Outlet />
      </Box>
      <AssistantLauncher />
    </Box>
  );
}
