import { useState, useEffect, useCallback } from 'react';
import { ordersApi, inventoryApi, PRODUCT_IDS } from '../api/client.js';

// ─── BADGE ────────────────────────────────────────────────────────────────────
function StatusBadge({ status }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{status}</span>;
}

// ─── FORMAT DATE ─────────────────────────────────────────────────────────────
function fmtDate(dt) {
  if (!dt) return '—';
  return new Date(dt).toLocaleString('en-US', {
    month: 'short', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hour12: false,
  });
}

// ─── CREATE ORDER FORM ────────────────────────────────────────────────────────
const STATUS_OPTIONS = ['CONFIRMED','PENDING','SHIPPED','CANCELLED'];

function CreateOrderForm({ onSuccess, addToast, products }) {
  const [form, setForm]       = useState({ customerId: '', productId: '', quantity: 1 });
  const [loading, setLoading] = useState(false);

  const set = (k, v) => setForm((f) => ({ ...f, [k]: v }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.customerId.trim() || !form.productId) {
      addToast('Customer ID and Product are required', 'error');
      return;
    }
    setLoading(true);
    try {
      const res = await ordersApi.create({
        customerId: form.customerId.trim(),
        productId:  form.productId,
        quantity:   Number(form.quantity),
      });
      addToast(`Order #${res.data?.id} created — status: ${res.data?.status}`, 'success');
      setForm({ customerId: '', productId: '', quantity: 1 });
      onSuccess();
    } catch (e) {
      addToast(`Create failed: ${e.message}`, 'error');
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit}>
      <div className="form-row mb-sm">
        <div className="form-group">
          <label className="form-label">Customer ID</label>
          <input
            className="form-input"
            placeholder="e.g. CUST-001"
            value={form.customerId}
            onChange={(e) => set('customerId', e.target.value)}
          />
        </div>
        <div className="form-group">
          <label className="form-label">Product</label>
          <select
            className="form-select"
            value={form.productId}
            onChange={(e) => set('productId', e.target.value)}
          >
            <option value="">— Select Product —</option>
            {products.map((p) => (
              <option key={p.productId} value={p.productId}>
                {p.productId} — {p.productName} ({p.availableStock} avail)
              </option>
            ))}
            {/* fallback if products not loaded */}
            {!products.length && PRODUCT_IDS.map((id) => (
              <option key={id} value={id}>{id}</option>
            ))}
          </select>
        </div>
        <div className="form-group" style={{ maxWidth: 100 }}>
          <label className="form-label">Qty</label>
          <input
            className="form-input"
            type="number"
            min="1"
            value={form.quantity}
            onChange={(e) => set('quantity', e.target.value)}
          />
        </div>
      </div>
      <button
        className="btn btn-primary"
        type="submit"
        disabled={loading}
      >
        {loading ? <><span className="spinner" style={{ width:12, height:12, borderWidth:1.5 }} /> Placing…</> : '+ Place Order'}
      </button>
    </form>
  );
}

// ─── INLINE STATUS UPDATER ────────────────────────────────────────────────────
function StatusUpdater({ order, onUpdate, addToast }) {
  const [newStatus, setNewStatus] = useState('');
  const [loading,   setLoading]   = useState(false);

  const handleUpdate = async () => {
    if (!newStatus) return;
    setLoading(true);
    try {
      await ordersApi.updateStatus(order.id, newStatus);
      addToast(`Order #${order.id} → ${newStatus}`, 'success');
      setNewStatus('');
      onUpdate();
    } catch (e) {
      addToast(`Update failed: ${e.message}`, 'error');
    } finally {
      setLoading(false);
    }
  };

  const nextStatuses = STATUS_OPTIONS.filter((s) => s !== order.status);

  return (
    <div className="flex items-center gap-sm">
      <select
        className="form-select"
        style={{ padding: '4px 28px 4px 8px', fontSize: 11, width: 120 }}
        value={newStatus}
        onChange={(e) => setNewStatus(e.target.value)}
      >
        <option value="">Change…</option>
        {nextStatuses.map((s) => (
          <option key={s} value={s}>{s}</option>
        ))}
      </select>
      <button
        className="btn btn-ghost btn-xs"
        disabled={!newStatus || loading}
        onClick={handleUpdate}
      >
        {loading ? '…' : 'Apply'}
      </button>
    </div>
  );
}

// ─── ORDERS PANEL ─────────────────────────────────────────────────────────────
const ALL_STATUSES = ['ALL', 'PENDING', 'CONFIRMED', 'SHIPPED', 'CANCELLED'];

export default function OrdersPanel({ addToast }) {
  const [orders,   setOrders]   = useState([]);
  const [products, setProducts] = useState([]);
  const [loading,  setLoading]  = useState(true);
  const [filter,   setFilter]   = useState('ALL');
  const [search,   setSearch]   = useState('');

  const loadOrders = useCallback(async () => {
    try {
      const res = await ordersApi.getAll();
      setOrders(res?.data || []);
    } catch (e) {
      addToast(`Failed to load orders: ${e.message}`, 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  const loadProducts = useCallback(async () => {
    const prods = await inventoryApi.getAllProducts();
    setProducts(prods);
  }, []);

  useEffect(() => {
    loadOrders();
    loadProducts();
    const id = setInterval(loadOrders, 15000);
    return () => clearInterval(id);
  }, [loadOrders, loadProducts]);

  // Filtered + sorted list
  const displayed = orders
    .filter((o) => filter === 'ALL' || o.status === filter)
    .filter((o) => {
      if (!search.trim()) return true;
      const q = search.toLowerCase();
      return (
        String(o.id).includes(q) ||
        o.customerId?.toLowerCase().includes(q) ||
        o.productId?.toLowerCase().includes(q)
      );
    })
    .sort((a, b) => b.id - a.id);

  // Status counts for tabs
  const counts = orders.reduce(
    (acc, o) => { acc[o.status] = (acc[o.status] || 0) + 1; return acc; },
    {}
  );

  return (
    <div>
      {/* ── Header ── */}
      <div className="page-header fade-up">
        <div>
          <div className="page-title">Order <span className="page-title-accent">Queue</span></div>
          <div className="page-desc">Place, track, and update supply chain orders</div>
        </div>
        <button className="btn btn-ghost btn-sm" onClick={loadOrders}>↺ Refresh</button>
      </div>

      {/* ── Create Order ── */}
      <div className="panel mb-lg fade-up fade-up-1">
        <div className="panel-header">
          <div className="panel-title">◈ New Order</div>
        </div>
        <div className="panel-body">
          <CreateOrderForm onSuccess={loadOrders} addToast={addToast} products={products} />
        </div>
      </div>

      {/* ── Filter Tabs + Search ── */}
      <div className="flex items-center justify-between mb-md fade-up fade-up-2" style={{ flexWrap: 'wrap', gap: 10 }}>
        <div className="tabs">
          {ALL_STATUSES.map((s) => (
            <button
              key={s}
              className={`tab ${filter === s ? 'active' : ''}`}
              onClick={() => setFilter(s)}
            >
              {s}
              {s !== 'ALL' && counts[s] ? ` (${counts[s]})` : s === 'ALL' ? ` (${orders.length})` : ''}
            </button>
          ))}
        </div>
        <input
          className="form-input"
          style={{ width: 220 }}
          placeholder="Search by ID, customer, product…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {/* ── Orders Table ── */}
      <div className="panel fade-up fade-up-3">
        <div className="panel-body" style={{ padding: 0 }}>
          {loading ? (
            <div className="loading-state"><div className="spinner" /> Loading orders…</div>
          ) : displayed.length === 0 ? (
            <div className="empty-state">
              <div className="empty-icon">◻</div>
              <div className="empty-title">No orders found</div>
              <div className="empty-desc">
                {filter !== 'ALL' ? `No ${filter} orders` : 'Place your first order above'}
              </div>
            </div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Order ID</th>
                    <th>Customer</th>
                    <th>Product</th>
                    <th>Qty</th>
                    <th>Status</th>
                    <th>Created</th>
                    <th>Update Status</th>
                  </tr>
                </thead>
                <tbody>
                  {displayed.map((o) => (
                    <tr key={o.id}>
                      <td className="td-id">#{o.id}</td>
                      <td className="td-mono">{o.customerId}</td>
                      <td className="td-mono">{o.productId}</td>
                      <td className="td-mono" style={{ textAlign: 'right' }}>{o.quantity}</td>
                      <td><StatusBadge status={o.status} /></td>
                      <td style={{ fontSize: 11, color: 'var(--text-secondary)' }}>{fmtDate(o.createdAt)}</td>
                      <td>
                        {o.status !== 'CANCELLED' && o.status !== 'SHIPPED' ? (
                          <StatusUpdater order={o} onUpdate={loadOrders} addToast={addToast} />
                        ) : (
                          <span style={{ fontSize: 10, color: 'var(--text-dim)' }}>
                            {o.status === 'SHIPPED' ? 'In transit' : 'Closed'}
                          </span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
