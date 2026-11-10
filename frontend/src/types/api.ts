export type Role = 'RESTAURANT' | 'WAREHOUSE_STAFF' | 'ADMIN';

export type ProductCategory =
  | 'RICE_GRAINS'
  | 'SPICES_CONDIMENTS'
  | 'SEAFOOD_MEAT'
  | 'DAIRY_OILS'
  | 'PRODUCE'
  | 'BEVERAGES';

export type OrderStatus = 'PLACED' | 'CONFIRMED' | 'PACKED' | 'DELIVERED' | 'CANCELLED';

export interface UserProfile {
  id: number;
  email: string;
  fullName: string;
  role: Role;
  restaurantName: string | null;
  restaurantCity: string | null;
  assignedWarehouseId: number | null;
  assignedWarehouseCode: string | null;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfile;
}

export interface Warehouse {
  id: number;
  code: string;
  name: string;
  city: string;
  province: string;
  address: string;
  coldStorage: boolean;
  active: boolean;
}

export interface Product {
  id: number;
  sku: string;
  name: string;
  category: ProductCategory;
  unit: string;
  unitPriceLkr: number;
  perishable: boolean;
  description: string | null;
  active: boolean;
}

export interface WarehouseStockSummary {
  productId: number;
  sku: string;
  productName: string;
  category: ProductCategory;
  unit: string;
  unitPriceLkr: number;
  perishable: boolean;
  availableQuantity: number;
  earliestExpiryDate: string;
  activeBatchCount: number;
}

export interface InventoryBatch {
  id: number;
  warehouseId: number;
  warehouseCode: string;
  productId: number;
  productSku: string;
  productName: string;
  batchNumber: string;
  expiryDate: string;
  quantityOnHand: number;
  expired: boolean;
  receivedAt: string;
}

export interface BatchAllocation {
  batchId: number;
  batchNumber: string;
  expiryDate: string;
  quantityAllocated: number;
}

export interface OrderItem {
  id: number;
  productId: number;
  productSku: string;
  productName: string;
  unit: string;
  quantity: number;
  unitPriceLkr: number;
  lineTotalLkr: number;
  batchAllocations: BatchAllocation[];
}

export interface Order {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  warehouseId: number;
  warehouseCode: string;
  warehouseName: string;
  restaurantUserId: number;
  restaurantName: string;
  restaurantEmail: string;
  totalAmountLkr: number;
  deliveryNotes: string | null;
  placedAt: string;
  confirmedAt: string | null;
  packedAt: string | null;
  deliveredAt: string | null;
  cancelledAt: string | null;
  items: OrderItem[];
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
