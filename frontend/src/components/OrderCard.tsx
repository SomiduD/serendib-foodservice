import { formatLkr } from '../api/client';
import type { Order, OrderStatus } from '../types/api';

const LIFECYCLE_STEPS: OrderStatus[] = ['PLACED', 'CONFIRMED', 'PACKED', 'DELIVERED'];

interface OrderCardProps {
  order: Order;
  canManageStatus?: boolean;
  canCancelAsRestaurant?: boolean;
  onTransition?: (orderId: number, nextStatus: OrderStatus) => Promise<void>;
  busy?: boolean;
}

export function OrderCard({
  order,
  canManageStatus = false,
  canCancelAsRestaurant = false,
  onTransition,
  busy = false,
}: OrderCardProps) {
  const stepIndex = LIFECYCLE_STEPS.indexOf(order.status);

  const nextFulfillmentStatus: OrderStatus | null =
    order.status === 'PLACED'
      ? 'CONFIRMED'
      : order.status === 'CONFIRMED'
        ? 'PACKED'
        : order.status === 'PACKED'
          ? 'DELIVERED'
          : null;

  return (
    <div className="card">
      <div className="row-between">
        <div>
          <strong>{order.orderNumber}</strong>{' '}
          <span className="badge badge-neutral">{order.warehouseCode}</span>{' '}
          {order.status === 'CANCELLED' ? (
            <span className="badge badge-danger">CANCELLED</span>
          ) : order.status === 'DELIVERED' ? (
            <span className="badge badge-ok">DELIVERED</span>
          ) : (
            <span className="badge badge-warn">{order.status}</span>
          )}
          <div className="muted">
            {order.restaurantName} · Hub: {order.warehouseName} · Placed{' '}
            {new Date(order.placedAt).toLocaleString('en-LK')}
          </div>
        </div>
        <div style={{ textAlign: 'right' }}>
          <div style={{ fontWeight: 700, fontSize: '1.05rem', color: '#0f5c43' }}>
            {formatLkr(order.totalAmountLkr)}
          </div>
          {order.deliveryNotes && <div className="muted">Note: {order.deliveryNotes}</div>}
        </div>
      </div>

      {order.status !== 'CANCELLED' && (
        <div className="stepper">
          {LIFECYCLE_STEPS.map((step, idx) => (
            <span key={step} className={`step-pill ${idx <= stepIndex ? 'done' : ''}`}>
              {idx + 1}. {step}
            </span>
          ))}
        </div>
      )}

      <table style={{ marginTop: '0.65rem' }}>
        <thead>
          <tr>
            <th>Product</th>
            <th>Qty</th>
            <th>Line Total</th>
            <th>FEFO Batch Allocations (Earliest Expiry First)</th>
          </tr>
        </thead>
        <tbody>
          {order.items.map((item) => (
            <tr key={item.id}>
              <td>
                <strong>{item.productName}</strong>
                <div className="muted">
                  {item.productSku} · {item.unit}
                </div>
              </td>
              <td>{item.quantity}</td>
              <td>{formatLkr(item.lineTotalLkr)}</td>
              <td>
                {item.batchAllocations.map((alloc) => (
                  <div key={`${item.id}-${alloc.batchId}`} className="muted">
                    <span className="badge badge-neutral">{alloc.batchNumber}</span> ×{' '}
                    {alloc.quantityAllocated} (Exp: {alloc.expiryDate})
                  </div>
                ))}
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {onTransition && (
        <div style={{ display: 'flex', gap: '0.5rem', marginTop: '0.85rem', flexWrap: 'wrap' }}>
          {canManageStatus && nextFulfillmentStatus && (
            <button
              className="btn btn-primary btn-sm"
              disabled={busy}
              onClick={() => onTransition(order.id, nextFulfillmentStatus)}
            >
              Advance to {nextFulfillmentStatus}
            </button>
          )}
          {canManageStatus && (order.status === 'PLACED' || order.status === 'CONFIRMED') && (
            <button
              className="btn btn-danger btn-sm"
              disabled={busy}
              onClick={() => onTransition(order.id, 'CANCELLED')}
            >
              Cancel & Restore Stock
            </button>
          )}
          {canCancelAsRestaurant && order.status === 'PLACED' && (
            <button
              className="btn btn-danger btn-sm"
              disabled={busy}
              onClick={() => onTransition(order.id, 'CANCELLED')}
            >
              Cancel Order
            </button>
          )}
        </div>
      )}
    </div>
  );
}
