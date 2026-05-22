import { useState, useEffect, useCallback } from 'react';
import { ordersApi, inventoryApi } from '../api/client.js';

// ─── STATUS BADGE ────────────────────────────────────────────────────────────
function StatusBadge({ status }) {
  return (
    <span className={`badge badge-${status.toLowerCase()}`}>
      {status}
    </span>
  );
}

// ─── STAT CARD ───────────────────────────────────────────────────────────────
function StatCard({ label, value, sub, accentColor, delay = 0 }) {
  return (
    <div
      className="stat-card fade-up"
      style={{ '--accent-color': accentColor, animationDelay: `${delay}ms` }}
    >
      <div className="stat-label">{label}</div>
      <div className="stat-value">{value ?? '—'}</div>
      {sub && <div className="stat-sub">{sub}</div>}
    </div>
  );
}

// ─── ACTIVITY FEED ───────────────────────────────────────────────────────────
const STATUS_COLORS = {
  CONFIRMED: 'var(--green)',
  PENDING:   'var(--yellow)',
  SHIPPED:   'var(--blue)',
  CANCELLED: 'var(--red)',
};

function ActivityFeed({ orders, onViewOrders }) {
  const recent = [...orders]
    .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
    .slice(0, 8);

  if (!recent.length) {
    return (
      <div className="empty-state">
        <div className="empty-icon">◈</div>
        <div className="empty-title">No Activity</div>
        <div className="empty-desc">Orders will appear here once placed</div>
      </div>
    );
  }

  return (
    <div>
      {recent.map((o) => (
        <div key={o.id} className="activity-item">
          <div
            className="activity-dot"
            style={{ background: STATUS_COLORS[o.status] || 'var(--text-dim)' }}
          />
          <div className="activity-text">
            Order{' '}
            <span style={{ color: 'var(--amber)', fontWeight: 700 }}>#{o.id}</span>
            {' '}— {o.customerId} · {o.productId} ×{o.quantity}
          </div>
          <div className="activity-time">
            <StatusBadge status={o.status} />
          </div>
        </div>
      ))}
      <div style={{ marginTop: 12, textAlign: 'right' }}>
        <button className="btn btn-ghost btn-sm" onClick={onViewOrders}>
          View All Orders →
        </button>
      </div>
    </div>
  );
}

// ─── INVENTORY SUMMARY ────────────────────────────────────────────────────────
function InventorySummary({ products }) {
  const lowStock = products.filter((p) => p.availableStock < 50);

  if (!products.length) {
    return (
      <div className="loading-state">
        <div className="spinner" /> Loading inventory…
      </div>
    );
  }

  return (
    <div>
      {products.map((p) => {
        const pct = Math.max(0, Math.min(100, (p.availableStock / (p.totalStock || 1)) * 100));
        const level = pct > 50 ? 'high' : pct > 20 ? 'medium' : 'low';
        return (
          <div key={p.productId} style={{ marginBottom: 10 }}>
            <div className="flex justify-between items-center" style={{ marginBottom: 4 }}>
              <span style={{ fontSize: 11, color: 'var(--text-primary)' }}>{p.productName}</span>
              <span style={{ fontSize: 10, color: level === 'low' ? 'var(--red)' : 'var(--text-secondary)', fontFamily: 'var(--font-mono)' }}>
                {p.availableStock} avail
              </span>
            </div>
            <div className="stock-bar-track">
              <div className={`stock-bar-fill ${level}`} style={{ width: `${pct}%` }} />
            </div>
          </div>
        );
      })}

      {lowStock.length > 0 && (
        <div
          style={{
            marginTop: 14,
            padding: '8px 12px',
            background: 'rgba(239,68,68,0.08)',
            border: '1px solid rgba(239,68,68,0.2)',
            borderRadius: 3,
            fontSize: 11,
            color: 'var(--red)',
          }}
        >
          ⚠ {lowStock.length} product{lowStock.length > 1 ? 's' : ''} with low stock
        </div>
      )}
    </div>
  );
}

// ─── DASHBOARD ───────────────────────────────────────────────────────────────
export default function Dashboard({ addToast, setView, VIEWS }) {
  const [orders,   setOrders]   = useState([]);
  const [products, setProducts] = useState([]);
  const [loading,  setLoading]  = useState(true);

  const load = useCallback(async () => {
    try {
      const [ordRes, invRes] = await Promise.all([
        ordersApi.getAll(),
        inventoryApi.getAllProducts(),
      ]);
      setOrders(ordRes?.data || []);
      setProducts(invRes || []);
    } catch (e) {
      addToast(`Failed to load dashboard: ${e.message}`, 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    load();
    const id = setInterval(load, 20000);
    return () => clearInterval(id);
  }, [load]);

  const counts = orders.reduce(
    (acc, o) => { acc[o.status] = (acc[o.status] || 0) + 1; return acc; },
    {}
  );

  const totalAvail = products.reduce((sum, p) => sum + (p.availableStock || 0), 0);

  if (loading) {
    return (
      <div className="loading-state" style={{ height: '60vh' }}>
        <div className="spinner" />
        <span>Initializing command center…</span>
      </div>
    );
  }

  return (
    <div>
      {/* ── Page Title ── */}
      <div className="page-header fade-up">
        <div>
          <div className="page-title">
            Command <span className="page-title-accent">Overview</span>
          </div>
          <div className="page-desc">
            Real-time supply chain telemetry · auto-refresh every 20s
          </div>
        </div>
        <button className="btn btn-ghost btn-sm" onClick={load}>↺ Refresh</button>
      </div>

      {/* ── Stats ── */}
      <div className="grid-4 mb-lg">
        <StatCard label="Total Orders"   value={orders.length}            accentColor="var(--amber)"  delay={0}  />
        <StatCard label="Confirmed"      value={counts.CONFIRMED  || 0}   accentColor="var(--green)"  delay={50} sub="inventory reserved" />
        <StatCard label="Pending"        value={counts.PENDING    || 0}   accentColor="var(--yellow)" delay={100} sub="awaiting confirmation" />
        <StatCard label="Shipped"        value={counts.SHIPPED    || 0}   accentColor="var(--blue)"   delay={150} sub="in transit" />
      </div>

      <div className="grid-2 gap-md">
        {/* ── Activity Feed ── */}
        <div className="panel fade-up fade-up-2">
          <div className="panel-header">
            <div className="panel-title">◈ Recent Orders</div>
            <span className="text-muted" style={{ fontSize: 10 }}>{orders.length} total</span>
          </div>
          <div className="panel-body">
            <ActivityFeed orders={orders} onViewOrders={() => setView(VIEWS.ORDERS)} />
          </div>
        </div>

        {/* ── Inventory Summary ── */}
        <div className="panel fade-up fade-up-3">
          <div className="panel-header">
            <div className="panel-title">◈ Inventory Status</div>
            <span style={{ fontSize: 10, color: 'var(--green)' }}>
              {totalAvail.toLocaleString()} total available
            </span>
          </div>
          <div className="panel-body">
            <InventorySummary products={products} />
          </div>
        </div>
      </div>

      {/* ── Cancelled Row ── */}
      {counts.CANCELLED > 0 && (
        <div
          className="panel fade-up"
          style={{ marginTop: 16, borderColor: 'rgba(239,68,68,0.2)', '--accent-color': 'var(--red)' }}
        >
          <div className="panel-body" style={{ padding: '12px 16px' }}>
            <div className="flex items-center gap-sm">
              <span style={{ color: 'var(--red)', fontSize: 13 }}>●</span>
              <span style={{ color: 'var(--text-primary)', fontSize: 12 }}>
                <strong style={{ color: 'var(--red)' }}>{counts.CANCELLED}</strong> cancelled order{counts.CANCELLED > 1 ? 's' : ''} — stock has been auto-released back to inventory
              </span>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
