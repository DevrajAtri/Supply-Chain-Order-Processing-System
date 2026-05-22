import { useState, useCallback } from 'react';
import { notificationsApi } from '../api/client.js';

// ─── FORMAT DATE ─────────────────────────────────────────────────────────────
function fmtDate(dt) {
  if (!dt) return '—';
  return new Date(dt).toLocaleString('en-US', {
    month: 'short', day: '2-digit',
    hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false,
  });
}

// ─── EVENT TYPE DISPLAY ───────────────────────────────────────────────────────
const EVENT_CONFIG = {
  ORDER_CREATED: { label: 'Order Confirmed', icon: '✓', cls: 'created' },
  ORDER_SHIPPED: { label: 'Order Shipped',   icon: '↑', cls: 'shipped' },
};

function NotificationItem({ notification }) {
  const cfg = EVENT_CONFIG[notification.eventType] || { label: notification.eventType, icon: '●', cls: '' };

  return (
    <div className={`notification-item ${cfg.cls}`}>
      <div className={`notification-icon ${cfg.cls}`}>
        <span style={{ fontSize: 14 }}>{cfg.icon}</span>
      </div>
      <div className="notification-body">
        <div className="notification-message">{notification.message}</div>
        <div className="notification-meta">
          <span className={`badge badge-${cfg.cls === 'created' ? 'confirmed' : 'shipped'}`} style={{ fontSize: '9px' }}>
            {cfg.label}
          </span>
          {notification.orderId && (
            <span style={{ color: 'var(--amber-mid)' }}>Order #{notification.orderId}</span>
          )}
          <span>{fmtDate(notification.timestamp)}</span>
        </div>
      </div>
    </div>
  );
}

// ─── NOTIFICATIONS PANEL ──────────────────────────────────────────────────────
export default function NotificationsPanel({ addToast }) {
  const [customerId,     setCustomerId]     = useState('');
  const [notifications,  setNotifications]  = useState([]);
  const [loading,        setLoading]        = useState(false);
  const [searched,       setSearched]       = useState(false);
  const [lastCustomer,   setLastCustomer]   = useState('');

  const search = useCallback(async (cid) => {
    const id = (cid || customerId).trim();
    if (!id) { addToast('Enter a Customer ID to search', 'error'); return; }
    setLoading(true);
    setSearched(false);
    try {
      const res = await notificationsApi.getByCustomer(id);
      const list = res?.data || [];
      setNotifications([...list].sort((a, b) => new Date(b.timestamp) - new Date(a.timestamp)));
      setLastCustomer(id);
      setSearched(true);
      if (!list.length) addToast(`No notifications found for ${id}`, 'info');
    } catch (e) {
      addToast(`Search failed: ${e.message}`, 'error');
      setNotifications([]);
      setSearched(true);
    } finally {
      setLoading(false);
    }
  }, [customerId, addToast]);

  const handleKey = (e) => {
    if (e.key === 'Enter') search();
  };

  // Quick shortcuts
  const quickSearch = (cid) => {
    setCustomerId(cid);
    search(cid);
  };

  return (
    <div>
      {/* ── Header ── */}
      <div className="page-header fade-up">
        <div>
          <div className="page-title">Dispatch <span className="page-title-accent">Notifications</span></div>
          <div className="page-desc">View event-driven order notifications by customer</div>
        </div>
      </div>

      {/* ── How It Works ── */}
      <div
        className="panel mb-lg fade-up fade-up-1"
        style={{ borderColor: 'var(--amber-border)', background: 'var(--amber-ghost)' }}
      >
        <div className="panel-body" style={{ padding: '12px 16px' }}>
          <div style={{ display: 'flex', gap: 20, flexWrap: 'wrap', fontSize: 11, color: 'var(--text-secondary)' }}>
            <span>
              <span style={{ color: 'var(--amber)' }}>●</span>&nbsp;
              Notifications are generated automatically via RabbitMQ events
            </span>
            <span>
              <span style={{ color: 'var(--green)' }}>●</span>&nbsp;
              ORDER_CREATED fires when an order is confirmed with reserved stock
            </span>
            <span>
              <span style={{ color: 'var(--blue)' }}>●</span>&nbsp;
              ORDER_SHIPPED fires when you update an order status to SHIPPED
            </span>
          </div>
        </div>
      </div>

      {/* ── Search ── */}
      <div className="panel mb-lg fade-up fade-up-2">
        <div className="panel-header">
          <div className="panel-title">◈ Customer Lookup</div>
        </div>
        <div className="panel-body">
          <div className="search-bar mb-sm">
            <input
              className="form-input"
              placeholder="Enter Customer ID, e.g. CUST-001"
              value={customerId}
              onChange={(e) => setCustomerId(e.target.value)}
              onKeyDown={handleKey}
            />
            <button
              className="btn btn-primary"
              onClick={() => search()}
              disabled={loading}
            >
              {loading ? <><span className="spinner" style={{ width:12, height:12, borderWidth:1.5 }} /> Searching…</> : 'Search'}
            </button>
          </div>

          <div style={{ fontSize: 10, color: 'var(--text-secondary)', marginTop: 8 }}>
            <span>Quick search:&nbsp;</span>
            {['CUST-001','CUST-002','CUST-100','CUST-999'].map((cid) => (
              <button
                key={cid}
                onClick={() => quickSearch(cid)}
                style={{
                  background: 'none', border: '1px solid var(--border-bright)',
                  color: 'var(--text-secondary)', padding: '2px 8px', marginRight: 6,
                  borderRadius: 2, cursor: 'pointer', fontSize: 10,
                  fontFamily: 'var(--font-mono)',
                  transition: 'color 0.15s, border-color 0.15s',
                }}
                onMouseOver={(e) => { e.currentTarget.style.color='var(--amber)'; e.currentTarget.style.borderColor='var(--amber-border)'; }}
                onMouseOut={(e)  => { e.currentTarget.style.color='var(--text-secondary)'; e.currentTarget.style.borderColor='var(--border-bright)'; }}
              >
                {cid}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* ── Results ── */}
      {loading && (
        <div className="loading-state"><div className="spinner" /> Looking up notifications…</div>
      )}

      {!loading && searched && (
        <div className="fade-up">
          <div className="page-header" style={{ marginBottom: 12 }}>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
              <span style={{ color: 'var(--amber)' }}>{lastCustomer}</span>
              &nbsp;· {notifications.length} notification{notifications.length !== 1 ? 's' : ''}
            </div>
            {notifications.length > 0 && (
              <button className="btn btn-ghost btn-sm" onClick={() => search(lastCustomer)}>
                ↺ Refresh
              </button>
            )}
          </div>

          {notifications.length === 0 ? (
            <div className="empty-state">
              <div className="empty-icon">◻</div>
              <div className="empty-title">No Notifications</div>
              <div className="empty-desc">
                Place an order for this customer, then check back here
              </div>
            </div>
          ) : (
            <div className="notification-list">
              {notifications.map((n) => (
                <NotificationItem key={n.id} notification={n} />
              ))}
            </div>
          )}
        </div>
      )}

      {!loading && !searched && (
        <div className="empty-state" style={{ marginTop: 40 }}>
          <div className="empty-icon" style={{ fontSize: 40 }}>◈</div>
          <div className="empty-title">Enter a Customer ID above</div>
          <div className="empty-desc">
            Notifications are logged automatically when orders are confirmed or shipped
          </div>
        </div>
      )}
    </div>
  );
}
