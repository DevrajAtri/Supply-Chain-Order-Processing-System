import { useState, useEffect, useCallback } from 'react';
import { inventoryApi } from '../api/client.js';

// ─── STOCK BAR ────────────────────────────────────────────────────────────────
function StockBar({ available, total }) {
  const pct = total > 0 ? Math.min(100, (available / total) * 100) : 0;
  const level = pct > 50 ? 'high' : pct > 20 ? 'medium' : 'low';
  return (
    <div className="stock-bar-track">
      <div className={`stock-bar-fill ${level}`} style={{ width: `${pct}%` }} />
    </div>
  );
}

// ─── PRODUCT CARD ─────────────────────────────────────────────────────────────
function ProductCard({ product, onUpdate, addToast }) {
  const [mode,       setMode]    = useState(null); // 'reserve' | 'release' | null
  const [qty,        setQty]     = useState(1);
  const [loading,    setLoading] = useState(false);

  const total = (product.availableStock || 0) + (product.reservedStock || 0);
  const pct   = total > 0 ? Math.round((product.availableStock / total) * 100) : 0;
  const level = pct > 50 ? 'high' : pct > 20 ? 'medium' : 'low';

  const handleAction = async () => {
    const q = Number(qty);
    if (q < 1) { addToast('Quantity must be at least 1', 'error'); return; }
    setLoading(true);
    try {
      if (mode === 'reserve') {
        await inventoryApi.reserve(product.productId, q);
        addToast(`Reserved ${q} units of ${product.productName}`, 'success');
      } else {
        await inventoryApi.release(product.productId, q);
        addToast(`Released ${q} units of ${product.productName}`, 'info');
      }
      setMode(null);
      setQty(1);
      onUpdate();
    } catch (e) {
      addToast(`${mode === 'reserve' ? 'Reserve' : 'Release'} failed: ${e.message}`, 'error');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className={`product-card ${mode ? 'expanded' : ''}`}>
      {/* Card top */}
      <div className="product-id">{product.productId}</div>
      <div className="product-name">{product.productName}</div>

      {/* Stock bar */}
      <StockBar available={product.availableStock} total={total} />

      {/* Numbers */}
      <div className="product-stock-numbers">
        <div>
          <div className="stock-label">Available</div>
          <div className={`stock-number available ${level === 'low' ? 'low' : ''}`}>
            {product.availableStock}
          </div>
        </div>
        <div style={{ textAlign: 'center' }}>
          <div className="stock-label">Reserved</div>
          <div className="stock-number reserved">{product.reservedStock}</div>
        </div>
        <div style={{ textAlign: 'right' }}>
          <div className="stock-label">Total</div>
          <div className="stock-number">{total}</div>
        </div>
      </div>

      {/* Actions */}
      <div className="product-actions">
        <button
          className={`btn btn-sm ${mode === 'reserve' ? 'btn-danger' : 'btn-ghost'}`}
          onClick={() => setMode(mode === 'reserve' ? null : 'reserve')}
          disabled={product.availableStock === 0}
        >
          {mode === 'reserve' ? '✕ Cancel' : '↓ Reserve'}
        </button>
        <button
          className={`btn btn-sm ${mode === 'release' ? 'btn-danger' : 'btn-ghost'}`}
          onClick={() => setMode(mode === 'release' ? null : 'release')}
          disabled={product.reservedStock === 0}
        >
          {mode === 'release' ? '✕ Cancel' : '↑ Release'}
        </button>
      </div>

      {/* Inline form */}
      {mode && (
        <div className="inline-reserve-form">
          <div className="form-group" style={{ flex: 1 }}>
            <label className="form-label">{mode === 'reserve' ? 'Reserve qty' : 'Release qty'}</label>
            <input
              className="form-input"
              type="number"
              min="1"
              max={mode === 'reserve' ? product.availableStock : product.reservedStock}
              value={qty}
              onChange={(e) => setQty(e.target.value)}
            />
          </div>
          <button
            className={`btn btn-sm ${mode === 'reserve' ? 'btn-primary' : 'btn-success'}`}
            onClick={handleAction}
            disabled={loading}
          >
            {loading ? '…' : 'Confirm'}
          </button>
        </div>
      )}
    </div>
  );
}

// ─── INVENTORY PANEL ─────────────────────────────────────────────────────────
export default function InventoryPanel({ addToast }) {
  const [products, setProducts] = useState([]);
  const [loading,  setLoading]  = useState(true);
  const [search,   setSearch]   = useState('');

  const load = useCallback(async () => {
    try {
      const prods = await inventoryApi.getAllProducts();
      setProducts(prods);
    } catch (e) {
      addToast(`Failed to load inventory: ${e.message}`, 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    load();
    const id = setInterval(load, 30000);
    return () => clearInterval(id);
  }, [load]);

  // Reload a single product after action
  const reloadProduct = useCallback(async (productId) => {
    try {
      const res = await inventoryApi.getProduct(productId);
      if (res?.data) {
        setProducts((prev) => prev.map((p) => p.productId === productId ? res.data : p));
      }
    } catch {}
  }, []);

  const totalAvail    = products.reduce((s, p) => s + p.availableStock, 0);
  const totalReserved = products.reduce((s, p) => s + p.reservedStock, 0);
  const lowCount      = products.filter((p) => p.availableStock < 50).length;

  const displayed = products.filter((p) => {
    if (!search.trim()) return true;
    const q = search.toLowerCase();
    return p.productId.toLowerCase().includes(q) || p.productName.toLowerCase().includes(q);
  });

  return (
    <div>
      {/* ── Header ── */}
      <div className="page-header fade-up">
        <div>
          <div className="page-title">Inventory <span className="page-title-accent">Status</span></div>
          <div className="page-desc">Live stock levels · Reserve or release units per product</div>
        </div>
        <button className="btn btn-ghost btn-sm" onClick={load}>↺ Refresh</button>
      </div>

      {/* ── Summary Stats ── */}
      <div className="grid-3 mb-lg fade-up fade-up-1">
        <div className="stat-card" style={{ '--accent-color': 'var(--green)' }}>
          <div className="stat-label">Total Available</div>
          <div className="stat-value">{totalAvail.toLocaleString()}</div>
          <div className="stat-sub">across all products</div>
        </div>
        <div className="stat-card" style={{ '--accent-color': 'var(--yellow)' }}>
          <div className="stat-label">Total Reserved</div>
          <div className="stat-value">{totalReserved.toLocaleString()}</div>
          <div className="stat-sub">pending fulfillment</div>
        </div>
        <div className="stat-card" style={{ '--accent-color': lowCount > 0 ? 'var(--red)' : 'var(--green)' }}>
          <div className="stat-label">Low Stock Alerts</div>
          <div className="stat-value" style={{ color: lowCount > 0 ? 'var(--red)' : 'var(--green)' }}>
            {lowCount}
          </div>
          <div className="stat-sub">{lowCount === 0 ? 'All products well stocked' : 'products below 50 units'}</div>
        </div>
      </div>

      {/* ── Search ── */}
      <div className="mb-md fade-up fade-up-2">
        <input
          className="form-input"
          style={{ maxWidth: 280 }}
          placeholder="Search products…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {/* ── Product Grid ── */}
      {loading ? (
        <div className="loading-state"><div className="spinner" /> Loading inventory…</div>
      ) : (
        <div className="grid-auto fade-up fade-up-3">
          {displayed.map((p) => (
            <ProductCard
              key={p.productId}
              product={p}
              onUpdate={() => reloadProduct(p.productId)}
              addToast={addToast}
            />
          ))}
        </div>
      )}
    </div>
  );
}
