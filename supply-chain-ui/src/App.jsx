import { useState, useEffect, useCallback } from 'react';
import Sidebar from './components/Sidebar.jsx';
import Dashboard from './components/Dashboard.jsx';
import OrdersPanel from './components/OrdersPanel.jsx';
import InventoryPanel from './components/InventoryPanel.jsx';
import NotificationsPanel from './components/NotificationsPanel.jsx';
import { healthApi } from './api/client.js';

// ─── TOAST SYSTEM ────────────────────────────────────────────────────────────
export function useToast() {
  const [toasts, setToasts] = useState([]);

  const addToast = useCallback((message, type = 'info') => {
    const id = Date.now();
    setToasts((t) => [...t, { id, message, type }]);
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 3500);
  }, []);

  return { toasts, addToast };
}

function ToastContainer({ toasts }) {
  return (
    <div className="toast-container">
      {toasts.map((t) => (
        <div key={t.id} className={`toast toast-${t.type}`}>
          {t.message}
        </div>
      ))}
    </div>
  );
}

// ─── HEADER CLOCK ────────────────────────────────────────────────────────────
function HeaderClock() {
  const [time, setTime] = useState(new Date());
  useEffect(() => {
    const id = setInterval(() => setTime(new Date()), 1000);
    return () => clearInterval(id);
  }, []);
  const pad = (n) => String(n).padStart(2, '0');
  return (
    <div className="header-clock">
      {time.toLocaleDateString('en-US', { month:'short', day:'2-digit', year:'numeric' })}&nbsp;
      <span>
        {pad(time.getHours())}:{pad(time.getMinutes())}:{pad(time.getSeconds())}
      </span>
    </div>
  );
}

// ─── SERVICE STATUS ───────────────────────────────────────────────────────────
function ServiceStatus() {
  const [status, setStatus] = useState({ order: 'loading', inventory: 'loading', notification: 'loading' });

  const check = useCallback(async () => {
    const [o, i, n] = await Promise.allSettled([
      healthApi.checkOrder(),
      healthApi.checkInventory(),
      healthApi.checkNotification(),
    ]);
    setStatus({
      order:        o.status === 'fulfilled' && o.value ? 'online' : 'offline',
      inventory:    i.status === 'fulfilled' && i.value ? 'online' : 'offline',
      notification: n.status === 'fulfilled' && n.value ? 'online' : 'offline',
    });
  }, []);

  useEffect(() => {
    check();
    const id = setInterval(check, 30000);
    return () => clearInterval(id);
  }, [check]);

  return (
    <div className="service-status-bar">
      {[
        { key: 'order',        label: 'Orders' },
        { key: 'inventory',    label: 'Inventory' },
        { key: 'notification', label: 'Notify' },
      ].map(({ key, label }) => (
        <div key={key} className="svc-indicator">
          <div className={`svc-dot ${status[key]}`} />
          <span>{label}</span>
        </div>
      ))}
    </div>
  );
}

// ─── APP ─────────────────────────────────────────────────────────────────────
const VIEWS = { DASHBOARD: 'dashboard', ORDERS: 'orders', INVENTORY: 'inventory', NOTIFICATIONS: 'notifications' };

export default function App() {
  const [activeView, setActiveView] = useState(VIEWS.DASHBOARD);
  const { toasts, addToast } = useToast();

  const renderView = () => {
    switch (activeView) {
      case VIEWS.DASHBOARD:      return <Dashboard      addToast={addToast} setView={setActiveView} VIEWS={VIEWS} />;
      case VIEWS.ORDERS:         return <OrdersPanel    addToast={addToast} />;
      case VIEWS.INVENTORY:      return <InventoryPanel addToast={addToast} />;
      case VIEWS.NOTIFICATIONS:  return <NotificationsPanel addToast={addToast} />;
      default: return null;
    }
  };

  return (
    <div className="app">
      {/* ── HEADER ── */}
      <header className="header">
        <div className="header-brand">
          <div className="header-logo-mark" />
          <div>
            <div className="header-title">SCCS</div>
            <div className="header-subtitle">Supply Chain Command Center</div>
          </div>
        </div>
        <div className="header-right">
          <ServiceStatus />
          <HeaderClock />
        </div>
      </header>

      {/* ── SIDEBAR ── */}
      <Sidebar activeView={activeView} setActiveView={setActiveView} VIEWS={VIEWS} />

      {/* ── MAIN ── */}
      <main className="main">{renderView()}</main>

      {/* ── TOASTS ── */}
      <ToastContainer toasts={toasts} />
    </div>
  );
}
