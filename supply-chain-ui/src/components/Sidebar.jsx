// ─── ICONS (inline SVG, no dependencies) ────────────────────────────────────
const GridIcon = () => (
  <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.5">
    <rect x="1" y="1" width="5.5" height="5.5" rx="0.5"/>
    <rect x="9.5" y="1" width="5.5" height="5.5" rx="0.5"/>
    <rect x="1" y="9.5" width="5.5" height="5.5" rx="0.5"/>
    <rect x="9.5" y="9.5" width="5.5" height="5.5" rx="0.5"/>
  </svg>
);

const ListIcon = () => (
  <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.5">
    <line x1="2" y1="4" x2="14" y2="4"/>
    <line x1="2" y1="8" x2="14" y2="8"/>
    <line x1="2" y1="12" x2="14" y2="12"/>
  </svg>
);

const BoxIcon = () => (
  <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.5">
    <polyline points="2,5 8,2 14,5 14,11 8,14 2,11 2,5"/>
    <polyline points="2,5 8,8 14,5"/>
    <line x1="8" y1="8" x2="8" y2="14"/>
  </svg>
);

const BellIcon = () => (
  <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.5">
    <path d="M8 2C5.8 2 4 3.8 4 6v4l-1.5 2h11L12 10V6c0-2.2-1.8-4-4-4z"/>
    <path d="M6.5 12.5a1.5 1.5 0 003 0"/>
  </svg>
);

export default function Sidebar({ activeView, setActiveView, VIEWS }) {
  const navItems = [
    { key: VIEWS.DASHBOARD,     label: 'Overview',      Icon: GridIcon  },
    { key: VIEWS.ORDERS,        label: 'Orders',        Icon: ListIcon  },
    { key: VIEWS.INVENTORY,     label: 'Inventory',     Icon: BoxIcon   },
    { key: VIEWS.NOTIFICATIONS, label: 'Notifications', Icon: BellIcon  },
  ];

  return (
    <aside className="sidebar">
      <div className="sidebar-section-label">Navigation</div>

      {navItems.map(({ key, label, Icon }) => (
        <div
          key={key}
          className={`nav-item ${activeView === key ? 'active' : ''}`}
          onClick={() => setActiveView(key)}
        >
          <div className="nav-icon"><Icon /></div>
          <span>{label}</span>
        </div>
      ))}

      <div className="sidebar-footer">
        <div className="sidebar-footer-text">
          Supply Chain<br />Command Center<br />v1.0.0
        </div>
      </div>
    </aside>
  );
}
