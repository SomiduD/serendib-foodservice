import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { api, ApiError } from '../api/client';
import { OrderCard } from '../components/OrderCard';
import { useAuth } from '../context/AuthContext';
import type { InventoryBatch, Order, OrderStatus, Product, Warehouse } from '../types/api';

export function WarehousePortal() {
  const { user } = useAuth();
  const [tab, setTab] = useState<'orders' | 'inventory'>('orders');
  const [warehouses, setWarehouses] = useState<Warehouse[]>([]);
  const [warehouseId, setWarehouseId] = useState<number | null>(user?.assignedWarehouseId ?? null);
  const [orders, setOrders] = useState<Order[]>([]);
  const [statusFilter, setStatusFilter] = useState<OrderStatus | 'ALL'>('ALL');
  const [batches, setBatches] = useState<InventoryBatch[]>([]);
  const [expiringSoon, setExpiringSoon] = useState<InventoryBatch[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  // Receive batch form state
  const [productId, setProductId] = useState<number>(0);
  const [batchNumber, setBatchNumber] = useState('');
  const [expiryDate, setExpiryDate] = useState('');
  const [quantity, setQuantity] = useState(10);

  useEffect(() => {
    Promise.all([api.listWarehouses(), api.listProducts()])
      .then(([whs, prodPage]) => {
        setWarehouses(whs);
        setProducts(prodPage.content);
        if (prodPage.content.length > 0) setProductId(prodPage.content[0].id);
        if (!warehouseId && whs.length > 0) setWarehouseId(whs[0].id);
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to initialize console'));
  }, [warehouseId]);

  const loadData = useCallback(async () => {
    if (!warehouseId) return;
    try {
      const [ordList, batchList, expList] = await Promise.all([
        api.listOrders({
          warehouseId,
          status: statusFilter === 'ALL' ? undefined : statusFilter,
        }),
        api.listBatches(warehouseId, true),
        api.listExpiringSoon(warehouseId, 7),
      ]);
      setOrders(ordList);
      setBatches(batchList);
      setExpiringSoon(expList);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load warehouse data');
    }
  }, [warehouseId, statusFilter]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleTransition = async (orderId: number, nextStatus: OrderStatus) => {
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const updated = await api.updateOrderStatus(orderId, nextStatus);
      setSuccess(`Order ${updated.orderNumber} updated to ${updated.status}.`);
      await loadData();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Transition failed');
    } finally {
      setBusy(false);
    }
  };

  const handleReceiveBatch = async (e: FormEvent) => {
    e.preventDefault();
    if (!warehouseId || !productId) return;
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const created = await api.receiveBatch(warehouseId, {
        productId,
        batchNumber,
        expiryDate,
        quantity,
      });
      setSuccess(`Received batch ${created.batchNumber} (${created.quantityOnHand} units).`);
      setBatchNumber('');
      setQuantity(10);
      await loadData();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to receive batch');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="container">
      <div className="row-between" style={{ marginBottom: '1rem' }}>
        <div>
          <h2 style={{ margin: 0 }}>Warehouse Operations Console</h2>
          <div className="muted">
            {user?.assignedWarehouseCode
              ? `Assigned Hub: ${user.assignedWarehouseCode}`
              : 'Select a hub to manage fulfillment & FEFO batches'}
          </div>
        </div>
        {!user?.assignedWarehouseId && (
          <select
            className="select"
            style={{ width: '280px' }}
            value={warehouseId ?? ''}
            onChange={(e) => setWarehouseId(Number(e.target.value))}
          >
            {warehouses.map((w) => (
              <option key={w.id} value={w.id}>
                {w.code} — {w.name}
              </option>
            ))}
          </select>
        )}
      </div>

      <div className="tabs">
        <button
          className={`tab ${tab === 'orders' ? 'active' : ''}`}
          onClick={() => setTab('orders')}
        >
          Fulfillment Queue ({orders.length})
        </button>
        <button
          className={`tab ${tab === 'inventory' ? 'active' : ''}`}
          onClick={() => setTab('inventory')}
        >
          FEFO Batches & Expiry Alerts ({expiringSoon.length} expiring ≤ 7d)
        </button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {tab === 'orders' ? (
        <div className="stack">
          <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
            {(['ALL', 'PLACED', 'CONFIRMED', 'PACKED', 'DELIVERED', 'CANCELLED'] as const).map(
              (st) => (
                <button
                  key={st}
                  className={`btn btn-sm ${statusFilter === st ? 'btn-primary' : 'btn-secondary'}`}
                  onClick={() => setStatusFilter(st)}
                >
                  {st}
                </button>
              )
            )}
          </div>
          {orders.map((order) => (
            <OrderCard
              key={order.id}
              order={order}
              canManageStatus
              onTransition={handleTransition}
              busy={busy}
            />
          ))}
          {orders.length === 0 && <div className="card muted">No orders in this queue.</div>}
        </div>
      ) : (
        <div className="stack">
          {expiringSoon.length > 0 && (
            <div className="card" style={{ borderColor: '#f59e0b', background: '#fffbeb' }}>
              <h3 style={{ marginTop: 0, color: '#92400e' }}>
                Expiring Within 7 Days ({expiringSoon.length} batches)
              </h3>
              <table>
                <thead>
                  <tr>
                    <th>Batch</th>
                    <th>Product</th>
                    <th>Expiry Date</th>
                    <th>Qty On Hand</th>
                  </tr>
                </thead>
                <tbody>
                  {expiringSoon.map((b) => (
                    <tr key={b.id}>
                      <td><strong>{b.batchNumber}</strong></td>
                      <td>{b.productName} ({b.productSku})</td>
                      <td><span className="badge badge-warn">{b.expiryDate}</span></td>
                      <td>{b.quantityOnHand}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Receive New Stock Batch</h3>
            <form onSubmit={handleReceiveBatch} className="grid-2">
              <div>
                <label className="muted">Product</label>
                <select
                  className="select"
                  value={productId}
                  onChange={(e) => setProductId(Number(e.target.value))}
                >
                  {products.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.sku} — {p.name}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="muted">Batch Number</label>
                <input
                  className="input"
                  required
                  placeholder="e.g. CMB-PRWN-2026C"
                  value={batchNumber}
                  onChange={(e) => setBatchNumber(e.target.value)}
                />
              </div>
              <div>
                <label className="muted">Expiry Date</label>
                <input
                  className="input"
                  type="date"
                  required
                  value={expiryDate}
                  onChange={(e) => setExpiryDate(e.target.value)}
                />
              </div>
              <div>
                <label className="muted">Quantity Received</label>
                <input
                  className="input"
                  type="number"
                  min={1}
                  required
                  value={quantity}
                  onChange={(e) => setQuantity(Number(e.target.value))}
                />
              </div>
              <div>
                <button className="btn btn-primary" type="submit" disabled={busy}>
                  Receive Batch
                </button>
              </div>
            </form>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>All Warehouse Batches (FEFO Order)</h3>
            <table>
              <thead>
                <tr>
                  <th>Batch</th>
                  <th>Product</th>
                  <th>Expiry</th>
                  <th>Qty</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {batches.map((b) => (
                  <tr key={b.id}>
                    <td><strong>{b.batchNumber}</strong></td>
                    <td>{b.productName}</td>
                    <td>{b.expiryDate}</td>
                    <td>{b.quantityOnHand}</td>
                    <td>
                      {b.expired ? (
                        <span className="badge badge-danger">EXPIRED (Blocked)</span>
                      ) : b.quantityOnHand === 0 ? (
                        <span className="badge badge-neutral">DEPLETED</span>
                      ) : (
                        <span className="badge badge-ok">SELLABLE</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
