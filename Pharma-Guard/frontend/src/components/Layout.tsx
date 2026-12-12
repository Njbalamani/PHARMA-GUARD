import { useEffect, useMemo, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { Icon } from './ui';
import type { Role } from '../api/types';

const NAV: {
  group: string;
  items: { to: string; label: string; icon: string; roles?: Role[] }[];
}[] = [
  {
    group: 'Command',
    items: [
      { to: '/', label: 'Safety Overview', icon: 'dashboard' },
      { to: '/drugs', label: 'Drug Catalog', icon: 'pill' },
      { to: '/cases', label: 'Safety Cases', icon: 'case' }
    ]
  },
  {
    group: 'Operations',
    items: [
      { to: '/signals', label: 'Signal Detection', icon: 'radar' },
      { to: '/batches', label: 'Batch Traceability', icon: 'boxes' },
      { to: '/interactions', label: 'Interactions', icon: 'link' },
      { to: '/reports', label: 'Regulatory Reports', icon: 'file' }
    ]
  },
  {
    group: 'Governance',
    items: [
      { to: '/audit', label: 'Audit Trail', icon: 'shield', roles: ['ADMIN', 'AUDITOR'] },
      { to: '/profile', label: 'Profile & Access', icon: 'user' }
    ]
  }
];

const ROLE_LABEL: Record<Role, string> = {
  ADMIN: 'Administrator',
  PV_SPECIALIST: 'PV Specialist',
  QUALITY_OFFICER: 'Quality Officer',
  RESEARCHER: 'Researcher',
  AUDITOR: 'Auditor'
};

function pageTitle(path: string): string {
  const matched = NAV.flatMap((group) => group.items).find(
    (item) => item.to !== '/' && path.startsWith(item.to)
  );
  if (path === '/') return 'Safety Overview';
  return matched?.label ?? 'PharmaGuard';
}

export function Layout() {
  const { user, logout, hasRole } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    setMobileOpen(false);
  }, [location.pathname]);

  const visibleNav = useMemo(
    () =>
      NAV.map((group) => ({
        ...group,
        items: group.items.filter((item) => !item.roles || (user && item.roles.includes(user.role)))
      })).filter((group) => group.items.length > 0),
    [user]
  );

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="app-shell">
      <aside className={`sidebar ${mobileOpen ? 'open' : ''}`}>
        <Link to="/" className="brand">
          <span className="brand-mark">
            <Icon name="shield" size={22} />
          </span>
          <span>
            <strong>PharmaGuard</strong>
            <em>AI Safety Intelligence</em>
          </span>
        </Link>

        <div className="env-chip">
          <span className="pulse-dot" />
          Validation environment
        </div>

        <nav className="nav">
          {visibleNav.map((group) => (
            <div className="nav-group" key={group.group}>
              <span className="nav-group-label">{group.group}</span>
              {group.items.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/'}
                  className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                >
                  <Icon name={item.icon} />
                  <span>{item.label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="disclaimer-mini">
            <Icon name="warning" size={15} />
            <span>Decision support only. Not a substitute for qualified pharmacovigilance review.</span>
          </div>
          <div className="user-card">
            <span className="avatar">{user?.fullName?.slice(0, 1).toUpperCase() ?? 'U'}</span>
            <div>
              <strong>{user?.fullName}</strong>
              <span>{user ? ROLE_LABEL[user.role] : ''}</span>
            </div>
            <button className="icon-button" onClick={handleLogout} title="Sign out" aria-label="Sign out">
              <Icon name="logout" />
            </button>
          </div>
        </div>
      </aside>

      {mobileOpen ? <div className="sidebar-scrim" onClick={() => setMobileOpen(false)} /> : null}

      <div className="main-shell">
        <header className="topbar">
          <button className="icon-button mobile-only" onClick={() => setMobileOpen(true)} aria-label="Open navigation">
            <Icon name="clipboard" />
          </button>
          <div className="topbar-title">
            <span>PharmaGuard /</span>
            <strong>{pageTitle(location.pathname)}</strong>
          </div>
          <div className="topbar-right">
            <span className="data-chip">
              <Icon name="sparkles" size={14} />
              Synthetic demo data
            </span>
            <span className="topbar-date">
              {new Intl.DateTimeFormat('en', { weekday: 'short', month: 'short', day: 'numeric' }).format(
                new Date()
              )}
            </span>
            <span className="avatar small">{user?.fullName?.slice(0, 1).toUpperCase() ?? 'U'}</span>
          </div>
        </header>

        <main className="content">
          <Outlet />
          <footer className="app-footer">
            <span>PharmaGuard AI · Pharmacovigilance decision support platform</span>
            <span>
              AI outputs are advisory, transparent and require qualified human review. Do not use demo data for
              clinical decisions.
            </span>
          </footer>
        </main>
      </div>
    </div>
  );
}
