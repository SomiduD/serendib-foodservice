import type {
  AuthResponse,
  InventoryBatch,
  Order,
  OrderStatus,
  PageResponse,
  Product,
  ProductCategory,
  UserProfile,
  Warehouse,
  WarehouseStockSummary,
} from '../types/api';

const TOKEN_STORAGE_KEY = 'serendib_jwt_token';

export class ApiError extends Error {
  status: number;
  title?: string;

  constructor(status: number, message: string, title?: string) {
    super(message);
    this.status = status;
    this.title = title;
  }
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string> | undefined),
  };
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const response = await fetch(path, { ...options, headers });
  if (!response.ok) {
    let detail = `Request failed with status ${response.status}`;
    let title: string | undefined;
    try {
      const body = await response.json();
      if (body.detail) detail = body.detail;
      if (body.title) title = body.title;
    } catch {
      // non-JSON error body
    }
    throw new ApiError(response.status, detail, title);
  }

  return (await response.json()) as T;
}

export const api = {
  // Auth
  login: (email: string, password: string) =>
    request<AuthResponse>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }),

  registerRestaurant: (payload: {
    email: string;
    password: string;
    fullName: string;
    restaurantName: string;
    restaurantCity: string;
  }) =>
    request<AuthResponse>('/api/v1/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  me: () => request<UserProfile>('/api/v1/auth/me'),

  // Warehouses
  listWarehouses: () => request<Warehouse[]>('/api/v1/warehouses'),

  createWarehouse: (payload: {
    code: string;
    name: string;
    city: string;
    province: string;
    address: string;
    coldStorage: boolean;
  }) =>
    request<Warehouse>('/api/v1/warehouses', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  // Products
  listProducts: (params?: { category?: ProductCategory; search?: string }) => {
    const query = new URLSearchParams({ size: '100' });
    if (params?.category) query.set('category', params.category);
    if (params?.search) query.set('search', params.search);
    return request<PageResponse<Product>>(`/api/v1/products?${query.toString()}`);
  },

  createProduct: (payload: {
    sku: string;
    name: string;
    category: ProductCategory;
    unit: string;
    unitPriceLkr: number;
    perishable: boolean;
    description: string;
  }) =>
    request<Product>('/api/v1/products', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  // Inventory
  getWarehouseStock: (warehouseId: number) =>
    request<WarehouseStockSummary[]>(`/api/v1/warehouses/${warehouseId}/stock`),

  listBatches: (warehouseId: number, includeExpired = false) =>
    request<InventoryBatch[]>(
      `/api/v1/warehouses/${warehouseId}/batches?includeExpired=${includeExpired}`
    ),

  listExpiringSoon: (warehouseId: number, withinDays = 7) =>
    request<InventoryBatch[]>(
      `/api/v1/warehouses/${warehouseId}/batches/expiring-soon?withinDays=${withinDays}`
    ),

  receiveBatch: (
    warehouseId: number,
    payload: { productId: number; batchNumber: string; expiryDate: string; quantity: number }
  ) =>
    request<InventoryBatch>(`/api/v1/warehouses/${warehouseId}/batches`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  // Orders
  placeOrder: (payload: {
    warehouseId: number;
    deliveryNotes: string;
    items: { productId: number; quantity: number }[];
  }) =>
    request<Order>('/api/v1/orders', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  listOrders: (params?: { warehouseId?: number; status?: OrderStatus }) => {
    const query = new URLSearchParams();
    if (params?.warehouseId) query.set('warehouseId', String(params.warehouseId));
    if (params?.status) query.set('status', params.status);
    const qs = query.toString();
    return request<Order[]>(`/api/v1/orders${qs ? `?${qs}` : ''}`);
  },

  updateOrderStatus: (orderId: number, status: OrderStatus) =>
    request<Order>(`/api/v1/orders/${orderId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
};

export function formatLkr(amount: number): string {
  return `Rs. ${amount.toLocaleString('en-LK', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

export function formatCategory(category: ProductCategory): string {
  const labels: Record<ProductCategory, string> = {
    RICE_GRAINS: 'Rice & Grains',
    SPICES_CONDIMENTS: 'Spices & Condiments',
    SEAFOOD_MEAT: 'Seafood & Meat',
    DAIRY_OILS: 'Dairy & Oils',
    PRODUCE: 'Fresh Produce',
    BEVERAGES: 'Ceylon Tea & Beverages',
  };
  return labels[category];
}
