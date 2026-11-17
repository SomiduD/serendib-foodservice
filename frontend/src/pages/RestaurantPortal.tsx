import { useCallback, useEffect, useState } from 'react';
import { api, ApiError, formatCategory, formatLkr } from '../api/client';
import { OrderCard } from '../components/OrderCard';
import type { Order, OrderStatus, ProductCategory, Warehouse, WarehouseStockSummary } from '../types/api';

export function RestaurantPortal() {
  const [tab, setTab] = useState<'catalog' | 'orders'>('catalog');
  const [warehouses, setWarehouses] = useState<Warehouse[]>([]);
  const [selectedWarehouseId, setSelectedWarehouseId] = useState<number | null>(null);
  const [stock, setStock] = useState<WarehouseStockSummary[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [categoryFilter, setCategoryFilter] = useState<ProductCategory | 'ALL'>('ALL');
  const [search, setSearch] = useState('');
  const [cart, setCart] = useState<Record<number, number>>({});
  const [deliveryNotes, setDeliveryNotes] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api
      .listWarehouses()
      .then((list) => {
        setWarehouses(list);
        if (list.length > 0) setSelectedWarehouseId(list[0].id);
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load warehouses'));
  }, []);

  const loadStock = useCallback(async (warehouseId: number) => {
    try {
      const data = await api.getWarehouseStock(warehouseId);
      setStock(data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load warehouse stock');
    }
  }, []);

  const loadOrders = useCallback(async () => {
    try {
      const data = await api.listOrders();
      setOrders(data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load orders');
    }
  }, []);

  useEffect(() => {
    if (selectedWarehouseId !== null) {
      loadStock(selectedWarehouseId);
      setCart({});
    }
  }, [selectedWarehouseId, loadStock]);

  useEffect(() => {
    loadOrders();
  }, [loadOrders]);

  const filteredStock = stock.filter((item) => {
    if (categoryFilter !== 'ALL' && item.category !== categoryFilter) return false;
    if (
      search.trim() &&
      !item.productName.toLowerCase().includes(search.toLowerCase()) &&
      !item.sku.toLowerCase().includes(search.toLowerCase())
    ) {
      return false;
    }
    return true;
  });

  const updateCartQty = (productId: number, qty: number, maxQty: number) => {
    setCart((prev) => {
      const next = { ...prev };
      if (qty <= 0) {
        delete next[productId];
      } else {
        next[productId] = Math.min(qty, maxQty);
      }
      return next;
    });
  };

  const cartEntries = Object.entries(cart)
    .map(([pid, qty]) => {
      const item = stock.find((s) => s.productId === Number(pid));
      return item ? { item, qty } : null;
    })
    .filter((entry): entry is { item: WarehouseStockSummary; qty: number } => entry !== null);

  const cartTotal = cartEntries.reduce((sum, e) => sum + e.item.unitPriceLkr * e.qty, 0);

  const handlePlaceOrder = async () => {
    if (!selectedWarehouseId || cartEntries.length === 0) return;
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const placed = await api.placeOrder({
        warehouseId: selectedWarehouseId,
        deliveryNotes,
        items: cartEntries.map((e) => ({ productId: e.item.productId, quantity: e.qty })),
      });
      setCart({});
      setDeliveryNotes('');
      setSuccess(`Order ${placed.orderNumber} placed with FEFO batch allocation!`);
      await Promise.all([loadStock(selectedWarehouseId), loadOrders()]);
      setTab('orders');
    } catch (err) {
      setError(err instanceof ApiError ? `${err.title ?? 'Error'}: ${err.message}` : 'Order failed');
      await loadStock(selectedWarehouseId);
    } finally {
      setBusy(false);
    }
  };

  const handleCancelOrder = async (orderId: number, nextStatus: OrderStatus) => {
    setBusy(true);
    setError(null);
    try {
      await api.updateOrderStatus(orderId, nextStatus);
      setSuccess('Order cancelled and allocated stock restored.');
      await loadOrders();
      if (selectedWarehouseId) await loadStock(selectedWarehouseId);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to cancel order');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="container">
      <div className="tabs">
        <button
          className={`tab ${tab === 'catalog' ? 'active' : ''}`}
          onClick={() => setTab('catalog')}
        >
          Wholesale Catalog & Order ({cartEntries.length})
        </button>
        <button
          className={`tab ${tab === 'orders' ? 'active' : ''}`}
          onClick={() => setTab('orders')}
        >
          My Orders ({orders.length})
        </button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {tab === 'catalog' ? (
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 330px', gap: '1.25rem', alignItems: 'start' }}>
          <div className="stack">
            <div className="card">
              <div className="grid-2">
                <div>
                  <label className="muted">Sri Lankan Distribution Hub</label>
                  <select
                    className="select"
                    value={selectedWarehouseId ?? ''}
                    onChange={(e) => setSelectedWarehouseId(Number(e.target.value))}
                  >
                    {warehouses.map((w) => (
                      <option key={w.id} value={w.id}>
                        {w.code} — {w.name} ({w.city})
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="muted">Search Ingredients / SKU</label>
                  <input
                    className="input"
                    placeholder="e.g. Keeri Samba, Prawns, Cinnamon..."
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                  />
                </div>
              </div>
              <div style={{ display: 'flex', gap: '0.4rem', marginTop: '0.75rem', flexWrap: 'wrap' }}>
                {(
                  [
                    'ALL',
                    'SEAFOOD_MEAT',
                    'RICE_GRAINS',
                    'SPICES_CONDIMENTS',
                    'DAIRY_OILS',
                    'PRODUCE',
                    'BEVERAGES',
                  ] as const
                ).map((cat) => (
                  <button
                    key={cat}
                    className={`btn btn-sm ${categoryFilter === cat ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setCategoryFilter(cat)}
                  >
                    {cat === 'ALL' ? 'All Categories' : formatCategory(cat)}
                  </button>
                ))}
              </div>
            </div>

            <div className="grid-3">
              {filteredStock.map((item) => {
                const inCart = cart[item.productId] ?? 0;
                return (
                  <div key={item.productId} className="card stack">
                    <div className="row-between">
                      <span className="badge badge-neutral">{item.sku}</span>
                      {item.perishable && <span className="badge badge-warn">Perishable</span>}
                    </div>
                    <div>
                      <strong>{item.productName}</strong>
                      <div className="muted">
                        {formatCategory(item.category)} · {item.unit}
                      </div>
                    </div>
                    <div style={{ fontSize: '1.1rem', fontWeight: 700, color: '#0f5c43' }}>
                      {formatLkr(item.unitPriceLkr)}
                    </div>
                    <div className="muted">
                      Available: <strong>{item.availableQuantity}</strong> ({item.activeBatchCount}{' '}
                      active {item.activeBatchCount === 1 ? 'batch' : 'batches'})
                      <br />
                      Earliest FEFO Expiry: <strong>{item.earliestExpiryDate}</strong>
                    </div>
                    <div className="row-between" style={{ marginTop: 'auto' }}>
                      <input
                        type="number"
                        className="input"
                        style={{ width: '80px' }}
                        min={0}
                        max={item.availableQuantity}
                        value={inCart}
                        onChange={(e) =>
                          updateCartQty(item.productId, Number(e.target.value), item.availableQuantity)
                        }
                      />
                      <button
                        className="btn btn-primary btn-sm"
                        disabled={item.availableQuantity === 0}
                        onClick={() =>
                          updateCartQty(item.productId, inCart + 1, item.availableQuantity)
                        }
                      >
                        + Add
                      </button>
                    </div>
                  </div>
                );
              })}
              {filteredStock.length === 0 && (
                <div className="card muted">No non-expired stock matches your filter at this hub.</div>
              )}
            </div>
          </div>

          <div className="card stack" style={{ position: 'sticky', top: '1rem' }}>
            <h3 style={{ margin: 0 }}>Order Cart</h3>
            {cartEntries.length === 0 ? (
              <p className="muted">Select items from the warehouse catalog to build your B2B order.</p>
            ) : (
              <>
                {cartEntries.map(({ item, qty }) => (
                  <div key={item.productId} className="row-between">
                    <div>
                      <div style={{ fontWeight: 600, fontSize: '0.88rem' }}>{item.productName}</div>
                      <div className="muted">
                        {qty} × {formatLkr(item.unitPriceLkr)}
                      </div>
                    </div>
                    <button
                      className="btn btn-secondary btn-sm"
                      onClick={() => updateCartQty(item.productId, 0, item.availableQuantity)}
                    >
                      ×
                    </button>
                  </div>
                ))}
                <hr style={{ border: 'none', borderTop: '1px solid #dde3e0', width: '100%' }} />
                <div className="row-between">
                  <strong>Total (LKR)</strong>
                  <strong style={{ color: '#0f5c43' }}>{formatLkr(cartTotal)}</strong>
                </div>
                <div>
                  <label className="muted">Delivery Notes</label>
                  <input
                    className="input"
                    placeholder="e.g. Deliver before 6:30 AM kitchen prep"
                    value={deliveryNotes}
                    onChange={(e) => setDeliveryNotes(e.target.value)}
                  />
                </div>
                <button
                  className="btn btn-primary"
                  disabled={busy}
                  onClick={handlePlaceOrder}
                >
                  {busy ? 'Allocating FEFO Stock...' : 'Place B2B Order'}
                </button>
              </>
            )}
          </div>
        </div>
      ) : (
        <div className="stack">
          {orders.map((order) => (
            <OrderCard
              key={order.id}
              order={order}
              canCancelAsRestaurant
              onTransition={handleCancelOrder}
              busy={busy}
            />
          ))}
          {orders.length === 0 && (
            <div className="card muted">You haven&apos;t placed any orders yet.</div>
          )}
        </div>
      )}
    </div>
  );
}
