// ─── BASE URLS (proxied via Vite) ───────────────────────────────────────────
const ORDERS_BASE       = '/orders-api';
const INVENTORY_BASE    = '/inventory-api';
const NOTIFICATIONS_BASE = '/notifications-api';

// All 10 pre-seeded product IDs
export const PRODUCT_IDS = [
  'PROD-001','PROD-002','PROD-003','PROD-004','PROD-005',
  'PROD-006','PROD-007','PROD-008','PROD-009','PROD-010',
];

// ─── HELPER ─────────────────────────────────────────────────────────────────
async function request(url, options = {}) {
  const res = await fetch(url, {
    headers: { 'Content-Type': 'application/json', ...options.headers },
    ...options,
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.message || `HTTP ${res.status}`);
  return data;
}

// ─── ORDERS API ──────────────────────────────────────────────────────────────
export const ordersApi = {
  getAll: () =>
    request(`${ORDERS_BASE}/api/v1/orders`),

  getById: (id) =>
    request(`${ORDERS_BASE}/api/v1/orders/${id}`),

  create: (body) =>
    request(`${ORDERS_BASE}/api/v1/orders`, {
      method: 'POST',
      body: JSON.stringify(body),
    }),

  updateStatus: (id, status) =>
    request(`${ORDERS_BASE}/api/v1/orders/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
};

// ─── INVENTORY API ───────────────────────────────────────────────────────────
export const inventoryApi = {
  getProduct: (productId) =>
    request(`${INVENTORY_BASE}/api/v1/inventory/${productId}`),

  getAllProducts: async () => {
    const results = await Promise.allSettled(
      PRODUCT_IDS.map((id) => inventoryApi.getProduct(id))
    );
    return results
      .filter((r) => r.status === 'fulfilled')
      .map((r) => r.value?.data)
      .filter(Boolean);
  },

  reserve: (productId, quantity) =>
    request(`${INVENTORY_BASE}/api/v1/inventory/${productId}/reserve`, {
      method: 'PUT',
      body: JSON.stringify({ quantity: Number(quantity) }),
    }),

  // release uses @RequestParam — passed as query string
  release: (productId, quantity) =>
    request(`${INVENTORY_BASE}/api/v1/inventory/${productId}/release?quantity=${quantity}`, {
      method: 'PUT',
    }),
};

// ─── HEALTH API ──────────────────────────────────────────────────────────────
export const healthApi = {
  checkOrder: () =>
    fetch(`${ORDERS_BASE}/actuator/health`).then((r) => r.ok),
  checkInventory: () =>
    fetch(`${INVENTORY_BASE}/actuator/health`).then((r) => r.ok),
  checkNotification: () =>
    fetch(`${NOTIFICATIONS_BASE}/actuator/health`).then((r) => r.ok),
};

// ─── NOTIFICATIONS API ───────────────────────────────────────────────────────
export const notificationsApi = {
  getByCustomer: (customerId) =>
    request(`${NOTIFICATIONS_BASE}/api/v1/notifications/${customerId}`),

  getCount: (customerId) =>
    request(`${NOTIFICATIONS_BASE}/api/v1/notifications/${customerId}/count`),
};
