import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { api, ApiError, formatCategory, formatLkr } from '../api/client';
import { OrderCard } from '../components/OrderCard';
import type { Order, OrderStatus, Product, ProductCategory, Warehouse } from '../types/api';

export function AdminPortal() {
  const [tab, setTab] = useState<'overview' | 'catalog' | 'warehouses'>('overview');
  const [warehouses, setWarehouses] = useState<Warehouse[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  // Add Product form
  const [sku, setSku] = useState('');
  const [prodName, setProdName] = useState('');
  const [category, setCategory] = useState<ProductCategory>('SPICES_CONDIMENTS');
  const [unit, setUnit] = useState('1kg Pack');
  const [price, setPrice] = useState('4500');
  const [perishable, setPerishable] = useState(false);

  // Add Warehouse form
  const [whCode, setWhCode] = useState('');
  const [whName, setWhName] = useState('');
  const [whCity, setWhCity] = useState('');
  const [whProvince, setWhProvince] = useState('');
  const [whAddress, setWhAddress] = useState('');

  const loadAll = useCallback(async () => {
    try {
      const [whs, prodPage, ordList] = await Promise.all([
        api.listWarehouses(),
        api.listProducts(),
        api.listOrders(),
      ]);
      setWarehouses(whs);
      setProducts(prodPage.content);
      setOrders(ordList);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load admin dashboard');
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleCreateProduct = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const created = await api.createProduct({
        sku,
        name: prodName,
        category,
        unit,
        unitPriceLkr: Number(price),
        perishable,
        description: `${prodName} wholesale pack`,
      });
      setSuccess(`Created product ${created.sku} — ${created.name}`);
      setSku('');
      setProdName('');
      await loadAll();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to create product');
    } finally {
      setBusy(false);
    }
  };

  const handleCreateWarehouse = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      const created = await api.createWarehouse({
        code: whCode,
        name: whName,
        city: whCity,
        province: whProvince,
        address: whAddress,
        coldStorage: true,
      });
      setSuccess(`Created distribution hub ${created.code} — ${created.name}`);
      setWhCode('');
      setWhName('');
      setWhCity('');
      setWhProvince('');
      setWhAddress('');
      await loadAll();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to create warehouse');
    } finally {
      setBusy(false);
    }
  };

  const handleOrderTransition = async (orderId: number, nextStatus: OrderStatus) => {
    setBusy(true);
    setError(null);
    try {
      await api.updateOrderStatus(orderId, nextStatus);
      await loadAll();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to update order');
    } finally {
      setBusy(false);
    }
  };

  const totalRevenueLkr = orders
    .filter((o) => o.status !== 'CANCELLED')
    .reduce((sum, o) => sum + o.totalAmountLkr, 0);

  return (
    <div className="container">
      <div className="grid-3" style={{ marginBottom: '1.25rem' }}>
        <div className="card">
          <div className="muted">Sri Lankan Distribution Hubs</div>
          <div style={{ fontSize: '1.8rem', fontWeight: 700, color: '#0f5c43' }}>{warehouses.length}</div>
        </div>
        <div className="card">
          <div className="muted">Wholesale Catalog SKUs</div>
          <div style={{ fontSize: '1.8rem', fontWeight: 700, color: '#0f5c43' }}>{products.length}</div>
        </div>
        <div className="card">
          <div className="muted">Active Order Volume (LKR)</div>
          <div style={{ fontSize: '1.5rem', fontWeight: 700, color: '#0f5c43' }}>
            {formatLkr(totalRevenueLkr)}
          </div>
        </div>
      </div>

      <div className="tabs">
        <button className={`tab ${tab === 'overview' ? 'active' : ''}`} onClick={() => setTab('overview')}>
          All Orders ({orders.length})
        </button>
        <button className={`tab ${tab === 'catalog' ? 'active' : ''}`} onClick={() => setTab('catalog')}>
          Catalog Management
        </button>
        <button className={`tab ${tab === 'warehouses' ? 'active' : ''}`} onClick={() => setTab('warehouses')}>
          Regional Warehouses
        </button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {tab === 'overview' && (
        <div className="stack">
          {orders.map((order) => (
            <OrderCard
              key={order.id}
              order={order}
              canManageStatus
              onTransition={handleOrderTransition}
              busy={busy}
            />
          ))}
          {orders.length === 0 && <div className="card muted">No B2B orders placed yet.</div>}
        </div>
      )}

      {tab === 'catalog' && (
        <div className="stack">
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Add Wholesale Product</h3>
            <form onSubmit={handleCreateProduct} className="grid-2">
              <div>
                <label className="muted">SKU</label>
                <input className="input" required placeholder="SL-SPIC-005" value={sku} onChange={(e) => setSku(e.target.value)} />
              </div>
              <div>
                <label className="muted">Product Name</label>
                <input className="input" required placeholder="Matale Black Pepper" value={prodName} onChange={(e) => setProdName(e.target.value)} />
              </div>
              <div>
                <label className="muted">Category</label>
                <select className="select" value={category} onChange={(e) => setCategory(e.target.value as ProductCategory)}>
                  <option value="RICE_GRAINS">Rice & Grains</option>
                  <option value="SPICES_CONDIMENTS">Spices & Condiments</option>
                  <option value="SEAFOOD_MEAT">Seafood & Meat</option>
                  <option value="DAIRY_OILS">Dairy & Oils</option>
                  <option value="PRODUCE">Fresh Produce</option>
                  <option value="BEVERAGES">Ceylon Tea & Beverages</option>
                </select>
              </div>
              <div>
                <label className="muted">Unit</label>
                <input className="input" required value={unit} onChange={(e) => setUnit(e.target.value)} />
              </div>
              <div>
                <label className="muted">Unit Price (LKR)</label>
                <input className="input" type="number" step="0.01" required value={price} onChange={(e) => setPrice(e.target.value)} />
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', paddingTop: '1.25rem' }}>
                <input type="checkbox" checked={perishable} onChange={(e) => setPerishable(e.target.checked)} />
                <span>Perishable / Cold-Chain Item</span>
              </div>
              <div>
                <button className="btn btn-primary" type="submit" disabled={busy}>
                  Add Product
                </button>
              </div>
            </form>
          </div>

          <div className="card">
            <table>
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Name</th>
                  <th>Category</th>
                  <th>Unit</th>
                  <th>Price (LKR)</th>
                </tr>
              </thead>
              <tbody>
                {products.map((p) => (
                  <tr key={p.id}>
                    <td><strong>{p.sku}</strong></td>
                    <td>{p.name}</td>
                    <td>{formatCategory(p.category)}</td>
                    <td>{p.unit}</td>
                    <td>{formatLkr(p.unitPriceLkr)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'warehouses' && (
        <div className="stack">
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Add Sri Lankan Distribution Hub</h3>
            <form onSubmit={handleCreateWarehouse} className="grid-2">
              <div>
                <label className="muted">Hub Code</label>
                <input className="input" required placeholder="JFN-01" value={whCode} onChange={(e) => setWhCode(e.target.value)} />
              </div>
              <div>
                <label className="muted">Hub Name</label>
                <input className="input" required placeholder="Jaffna Northern Depot" value={whName} onChange={(e) => setWhName(e.target.value)} />
              </div>
              <div>
                <label className="muted">City</label>
                <input className="input" required placeholder="Jaffna" value={whCity} onChange={(e) => setWhCity(e.target.value)} />
              </div>
              <div>
                <label className="muted">Province</label>
                <input className="input" required placeholder="Northern Province" value={whProvince} onChange={(e) => setWhProvince(e.target.value)} />
              </div>
              <div>
                <label className="muted">Address</label>
                <input className="input" required placeholder="Hospital Road, Jaffna" value={whAddress} onChange={(e) => setWhAddress(e.target.value)} />
              </div>
              <div style={{ display: 'flex', alignItems: 'flex-end' }}>
                <button className="btn btn-primary" type="submit" disabled={busy}>
                  Create Hub
                </button>
              </div>
            </form>
          </div>

          <div className="grid-2">
            {warehouses.map((w) => (
              <div key={w.id} className="card">
                <div className="row-between">
                  <strong>{w.name}</strong>
                  <span className="badge badge-ok">{w.code}</span>
                </div>
                <div className="muted">
                  {w.city}, {w.province}
                  <br />
                  {w.address}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
