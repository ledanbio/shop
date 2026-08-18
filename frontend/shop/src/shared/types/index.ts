export interface ProductResponse {
  id: number;
  name: string;
  sku?: string;
  slug?: string;
  brand?: string;
  model?: string;
  barcode?: string;
  description?: string;
  price: number;
  oldPrice?: number;
  stockQuantity: number;
  lowStockThreshold?: number;
  weightGrams?: number;
  warrantyMonths?: number;
  countryOfOrigin?: string;
  imageUrl?: string;
  categoryName?: string;
  isActive?: boolean;
  isOnSale?: boolean;
  isFeatured?: boolean;
  attributes?: Record<string, any>;
  ratingAverage?: number;
  reviewsCount?: number;
  reviewsCountLabel?: string;
}

export interface ProductRequest {
  name: string;
  sku: string;
  slug: string;
  brand?: string;
  model?: string;
  barcode?: string;
  description?: string;
  price: number;
  oldPrice?: number;
  stockQuantity: number;
  lowStockThreshold?: number;
  weightGrams?: number;
  warrantyMonths?: number;
  countryOfOrigin?: string;
  categoryId: number;
  isActive?: boolean;
  isOnSale?: boolean;
  isFeatured?: boolean;
  attributes?: Record<string, any>;
}

export interface ProductFilterRequest {
  search?: string;
  attribute?: string;
  brands?: string;
  categoryId?: number;
  minPrice?: number;
  maxPrice?: number;
  sortBy?: 'price_asc' | 'price_desc' | 'name' | 'created_at' | string;
  page?: number;
  size?: number;
}

export interface FilterOptionResponse {
  value: string;
  label: string;
  count: number;
}

export interface PriceRangeResponse {
  min?: number | null;
  max?: number | null;
}

export interface AttributeFilterResponse {
  key: string;
  label: string;
  type: string;
  unit?: string | null;
  options: FilterOptionResponse[];
  min?: number | null;
  max?: number | null;
}

export interface ProductFiltersResponse {
  categories: FilterOptionResponse[];
  brands: FilterOptionResponse[];
  price: PriceRangeResponse;
  attributes: AttributeFilterResponse[];
}

export interface CategoryResponse {
  id: number;
  name: string;
  description?: string;
  productCount?: number;
  attributeSchema?: Record<string, any>;
}

export interface CategoryRequest {
  name: string;
  description?: string;
  attributeSchema?: Record<string, any>;
}

export interface CartItemDto {
  productId: number;
  productName: string;
  productImageUrl?: string;
  currentPrice: number;
  quantity: number;
  subtotal: number;
}

export interface CartResponse {
  items: CartItemDto[];
  totalItems: number;
  totalAmount: number;
}

export interface CartItemRequest {
  productId: number;
  quantity: number;
}

export type OrderStatus =
  | 'NEW'
  | 'PAID'
  | 'PROCESSING'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED';

export interface OrderItemResponse {
  productId: number;
  productName: string;
  productImageUrl?: string;
  snapshotPrice: number;
  quantity: number;
  subtotal: number;
}

export interface OrderResponse {
  id: number;
  orderNumber: string;
  userId: number;
  userEmail: string;
  status: OrderStatus;
  totalAmount: number;
  deliveryAddress?: string;
  deliveryPhone?: string;
  shippingAddress?: string;
  contactPhone?: string;
  paymentMethod?: string;
  items: OrderItemResponse[];
  createdAt: string;
  canBeCancelled?: boolean;
}

export interface CreateOrderItem {
  productId: number;
  quantity: number;
}

export interface CreateOrderRequest {
  items: CreateOrderItem[];
  deliveryAddress?: string;
  deliveryPhone?: string;
  shippingAddress?: string;
  contactPhone?: string;
  paymentMethod?: string;
  comment?: string;
}

export interface FavoriteResponse {
  productId: number;
  name: string;
  price: number;
  imageUrl?: string;
  categoryName?: string;
}

export type ReviewStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface ReviewResponse {
  id: number;
  productId: number;
  userId: number;
  authorName: string;
  rating: number;
  title?: string;
  text: string;
  status: ReviewStatus;
  imageUrls?: string[];
  createdAt: string;
}

export interface CreateReviewRequest {
  rating: number;
  title?: string;
  text: string;
  orderId: number;
}

export interface ProfileResponse {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  phone?: string;
}

export interface UpdateProfileRequest {
  firstName: string;
  lastName: string;
  phone?: string;
}

export interface SavedAddressResponse {
  id: number;
  name: string;
  address: string;
  phone?: string;
  defaultAddress: boolean;
}

export interface SavedAddressRequest {
  name: string;
  address: string;
  phone?: string;
  defaultAddress?: boolean;
}

export interface AuthResponse {
  userId: number;
  email: string;
  firstName: string;
  lastName: string;
  accessToken: string;
  refreshToken: string;
  tokenType: string;
}

export type Role = 'USER' | 'ADMIN';

export interface AdminUserResponse {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  empty?: boolean;
}

export interface LoginRequest {
  email?: string;
  password?: string;
}

export interface RegisterRequest {
  email?: string;
  password?: string;
  firstName?: string;
  lastName?: string;
}
