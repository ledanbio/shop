import type {
  ProductResponse,
  ProductRequest,
  ProductFilterRequest,
  ProductFiltersResponse,
  CategoryResponse,
  CategoryRequest,
  CartResponse,
  CartItemRequest,
  OrderResponse,
  CreateOrderRequest,
  FavoriteResponse,
  ReviewResponse,
  CreateReviewRequest,
  ProfileResponse,
  UpdateProfileRequest,
  SavedAddressResponse,
  SavedAddressRequest,
  AuthResponse,
  AdminUserResponse,
  OrderStatus,
  ReviewStatus,
  LoginRequest,
  RegisterRequest,
  Page,
} from '../types';

const BASE_URL = '/api/v1';

export class ApiError extends Error {
  status: number;
  data: any;

  constructor(status: number, message: string, data?: any) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.data = data;
  }
}

export const tokenStorage = {
  getAccessToken: () => localStorage.getItem('access_token'),
  getRefreshToken: () => localStorage.getItem('refresh_token'),
  getUser: () => {
    const raw = localStorage.getItem('auth_user');
    return raw ? JSON.parse(raw) : null;
  },
  setTokens: (accessToken: string, refreshToken: string, user?: any) => {
    localStorage.setItem('access_token', accessToken);
    localStorage.setItem('refresh_token', refreshToken);
    if (user) {
      localStorage.setItem('auth_user', JSON.stringify(user));
    }
  },
  clear: () => {
    localStorage.removeItem('access_token');
    localStorage.removeItem('refresh_token');
    localStorage.removeItem('auth_user');
  },
};

async function request<T>(
  endpoint: string,
  options: RequestInit = {},
  retry = true
): Promise<T> {
  const url = `${BASE_URL}${endpoint}`;
  const headers: Record<string, string> = {
    ...(options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }),
    ...(options.headers as Record<string, string>),
  };

  const token = tokenStorage.getAccessToken();
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  let response: Response;
  try {
    response = await fetch(url, {
      ...options,
      headers,
    });
  } catch (err: any) {
    throw new ApiError(0, err.message || 'Ошибка сети');
  }

  // Handle 401 & Token Refresh
  if (response.status === 401 && retry) {
    const refreshToken = tokenStorage.getRefreshToken();
    if (refreshToken) {
      try {
        const refreshRes = await fetch(`${BASE_URL}/auth/refresh`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ refreshToken }),
        });

        if (refreshRes.ok) {
          const authData: AuthResponse = await refreshRes.json();
          tokenStorage.setTokens(authData.accessToken, authData.refreshToken, {
            id: authData.userId,
            email: authData.email,
            firstName: authData.firstName,
            lastName: authData.lastName,
          });
          // Retry original request once
          return request<T>(endpoint, options, false);
        } else {
          tokenStorage.clear();
        }
      } catch {
        tokenStorage.clear();
      }
    }
  }

  // Handle non-OK status codes
  if (!response.ok) {
    let errorData: any = null;
    try {
      const errText = await response.text();
      if (errText && errText.trim()) {
        errorData = JSON.parse(errText);
      }
    } catch {
      // response is not json or empty
    }
    const message =
      errorData?.detail || errorData?.title || errorData?.message || `Ошибка запроса (${response.status})`;
    throw new ApiError(response.status, message, errorData);
  }

  // Handle 204 No Content, 0-length bodies, or empty responses safely
  if (response.status === 204 || response.headers.get('content-length') === '0') {
    return {} as T;
  }

  const rawText = await response.text();
  if (!rawText || !rawText.trim()) {
    return {} as T;
  }

  try {
    return JSON.parse(rawText) as T;
  } catch {
    return {} as T;
  }
}

// API methods
export const api = {
  // Auth
  auth: {
    login: async (body: LoginRequest): Promise<AuthResponse> => {
      const data = await request<AuthResponse>('/auth/login', {
        method: 'POST',
        body: JSON.stringify(body),
      });
      tokenStorage.setTokens(data.accessToken, data.refreshToken, {
        id: data.userId,
        email: data.email,
        firstName: data.firstName,
        lastName: data.lastName,
      });
      return data;
    },
    register: async (body: RegisterRequest): Promise<AuthResponse> => {
      const data = await request<AuthResponse>('/auth/register', {
        method: 'POST',
        body: JSON.stringify(body),
      });
      tokenStorage.setTokens(data.accessToken, data.refreshToken, {
        id: data.userId,
        email: data.email,
        firstName: data.firstName,
        lastName: data.lastName,
      });
      return data;
    },
    logout: async (): Promise<void> => {
      try {
        await request<void>('/auth/logout', { method: 'POST' });
      } finally {
        tokenStorage.clear();
      }
    },
  },

  // Products
  products: {
    getAll: (params: ProductFilterRequest = {}): Promise<Page<ProductResponse>> => {
      const query = new URLSearchParams();
      if (params.search) query.set('search', params.search);
      if (params.attribute) query.set('attribute', params.attribute);
      if (params.brands) query.set('brands', params.brands);
      if (params.categoryId !== undefined) query.set('categoryId', params.categoryId.toString());
      if (params.minPrice !== undefined) query.set('minPrice', params.minPrice.toString());
      if (params.maxPrice !== undefined) query.set('maxPrice', params.maxPrice.toString());
      if (params.sortBy) query.set('sortBy', params.sortBy);
      if (params.page !== undefined) query.set('page', params.page.toString());
      if (params.size !== undefined) query.set('size', params.size.toString());

      const qs = query.toString();
      return request<Page<ProductResponse>>(`/products${qs ? `?${qs}` : ''}`);
    },
    getById: (id: number): Promise<ProductResponse> => {
      return request<ProductResponse>(`/products/${id}`);
    },
    getFilters: (categoryId?: number): Promise<ProductFiltersResponse> => {
      const qs = categoryId !== undefined ? `?categoryId=${categoryId}` : '';
      return request<ProductFiltersResponse>(`/products/filters${qs}`);
    },
  },

  // Categories
  categories: {
    getAll: (): Promise<CategoryResponse[]> => {
      return request<CategoryResponse[]>('/categories');
    },
    getById: (id: number): Promise<CategoryResponse> => {
      return request<CategoryResponse>(`/categories/${id}`);
    },
  },

  // Cart
  cart: {
    get: (): Promise<CartResponse> => {
      return request<CartResponse>('/cart');
    },
    addItem: (productId: number, quantity = 1): Promise<void> => {
      const body: CartItemRequest = { productId, quantity };
      return request<void>('/cart/items', {
        method: 'POST',
        body: JSON.stringify(body),
      });
    },
    updateItem: (productId: number, quantity: number): Promise<void> => {
      const body: CartItemRequest = { productId, quantity };
      return request<void>(`/cart/items/${productId}`, {
        method: 'PUT',
        body: JSON.stringify(body),
      });
    },
    removeItem: (productId: number): Promise<void> => {
      return request<void>(`/cart/items/${productId}`, {
        method: 'DELETE',
      });
    },
    clear: (): Promise<void> => {
      return request<void>('/cart', {
        method: 'DELETE',
      });
    },
  },

  // Orders
  orders: {
    create: (body: CreateOrderRequest): Promise<OrderResponse> => {
      return request<OrderResponse>('/orders', {
        method: 'POST',
        body: JSON.stringify(body),
      });
    },
    getMyOrders: (page = 0, size = 10, sort = 'createdAt,desc'): Promise<Page<OrderResponse>> => {
      return request<Page<OrderResponse>>(`/orders/my?page=${page}&size=${size}&sort=${sort}`);
    },
    getById: (id: number): Promise<OrderResponse> => {
      return request<OrderResponse>(`/orders/${id}`);
    },
    cancel: (id: number): Promise<OrderResponse> => {
      return request<OrderResponse>(`/orders/${id}/cancel`, {
        method: 'POST',
      });
    },
  },

  // Favorites
  favorites: {
    getAll: (page = 0, size = 20): Promise<Page<FavoriteResponse>> => {
      return request<Page<FavoriteResponse>>(`/favorites?page=${page}&size=${size}`);
    },
    add: (productId: number): Promise<void> => {
      return request<void>(`/favorites/${productId}`, {
        method: 'POST',
      });
    },
    remove: (productId: number): Promise<void> => {
      return request<void>(`/favorites/${productId}`, {
        method: 'DELETE',
      });
    },
  },

  // Reviews
  reviews: {
    getByProduct: (productId: number, page = 0, size = 10): Promise<Page<ReviewResponse>> => {
      return request<Page<ReviewResponse>>(`/products/${productId}/reviews?page=${page}&size=${size}`);
    },
    create: (productId: number, body: CreateReviewRequest): Promise<ReviewResponse> => {
      return request<ReviewResponse>(`/products/${productId}/reviews`, {
        method: 'POST',
        body: JSON.stringify(body),
      });
    },
  },

  // Profile
  profile: {
    get: (): Promise<ProfileResponse> => {
      return request<ProfileResponse>('/profile');
    },
    update: (body: UpdateProfileRequest): Promise<ProfileResponse> => {
      return request<ProfileResponse>('/profile', {
        method: 'PUT',
        body: JSON.stringify(body),
      });
    },
    getAddresses: (): Promise<SavedAddressResponse[]> => {
      return request<SavedAddressResponse[]>('/profile/addresses');
    },
    addAddress: (body: SavedAddressRequest): Promise<SavedAddressResponse> => {
      return request<SavedAddressResponse>('/profile/addresses', {
        method: 'POST',
        body: JSON.stringify(body),
      });
    },
    updateAddress: (id: number, body: SavedAddressRequest): Promise<SavedAddressResponse> => {
      return request<SavedAddressResponse>(`/profile/addresses/${id}`, {
        method: 'PUT',
        body: JSON.stringify(body),
      });
    },
    deleteAddress: (id: number): Promise<void> => {
      return request<void>(`/profile/addresses/${id}`, {
        method: 'DELETE',
      });
    },
  },

  // Admin Endpoints
  admin: {
    // Products
    products: {
      getAll: (params: ProductFilterRequest = {}): Promise<Page<ProductResponse>> => {
        const query = new URLSearchParams();
        if (params.search) query.set('search', params.search);
        if (params.attribute) query.set('attribute', params.attribute);
        if (params.brands) query.set('brands', params.brands);
        if (params.categoryId !== undefined) query.set('categoryId', params.categoryId.toString());
        if (params.minPrice !== undefined) query.set('minPrice', params.minPrice.toString());
        if (params.maxPrice !== undefined) query.set('maxPrice', params.maxPrice.toString());
        if (params.sortBy) query.set('sortBy', params.sortBy);
        if (params.page !== undefined) query.set('page', params.page.toString());
        if (params.size !== undefined) query.set('size', params.size.toString());

        const qs = query.toString();
        return request<Page<ProductResponse>>(`/admin/products${qs ? `?${qs}` : ''}`);
      },
      create: (body: ProductRequest): Promise<ProductResponse> => {
        return request<ProductResponse>('/admin/products', {
          method: 'POST',
          body: JSON.stringify(body),
        });
      },
      update: (id: number, body: ProductRequest): Promise<ProductResponse> => {
        return request<ProductResponse>(`/admin/products/${id}`, {
          method: 'PUT',
          body: JSON.stringify(body),
        });
      },
      delete: (id: number): Promise<void> => {
        return request<void>(`/admin/products/${id}`, {
          method: 'DELETE',
        });
      },
      restore: (id: number): Promise<ProductResponse> => {
        return request<ProductResponse>(`/admin/products/${id}/restore`, {
          method: 'POST',
        });
      },
      uploadImage: async (id: number, file: File): Promise<{ imageUrl: string }> => {
        const formData = new FormData();
        formData.append('file', file);
        return request<{ imageUrl: string }>(`/products/${id}/image`, {
          method: 'POST',
          body: formData,
        });
      },
    },

    // Categories
    categories: {
      getAll: (): Promise<CategoryResponse[]> => {
        return request<CategoryResponse[]>('/admin/categories');
      },
      create: (body: CategoryRequest): Promise<CategoryResponse> => {
        return request<CategoryResponse>('/admin/categories', {
          method: 'POST',
          body: JSON.stringify(body),
        });
      },
      update: (id: number, body: CategoryRequest): Promise<CategoryResponse> => {
        return request<CategoryResponse>(`/admin/categories/${id}`, {
          method: 'PUT',
          body: JSON.stringify(body),
        });
      },
      delete: (id: number): Promise<void> => {
        return request<void>(`/admin/categories/${id}`, {
          method: 'DELETE',
        });
      },
    },

    // Orders
    orders: {
      getAll: (page = 0, size = 20, sort = 'createdAt,desc'): Promise<Page<OrderResponse>> => {
        return request<Page<OrderResponse>>(`/admin/orders?page=${page}&size=${size}&sort=${sort}`);
      },
      getOne: (id: number): Promise<OrderResponse> => {
        return request<OrderResponse>(`/admin/orders/${id}`);
      },
      updateStatus: (id: number, status: OrderStatus): Promise<OrderResponse> => {
        return request<OrderResponse>(`/admin/orders/${id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        });
      },
    },

    // Reviews
    reviews: {
      updateStatus: (id: number, status: ReviewStatus): Promise<ReviewResponse> => {
        return request<ReviewResponse>(`/admin/reviews/${id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        });
      },
    },

    // Users
    users: {
      getAll: (): Promise<AdminUserResponse[]> => {
        return request<AdminUserResponse[]>('/admin/users');
      },
      promote: (id: number): Promise<void> => {
        return request<void>(`/admin/users/${id}/promote`, {
          method: 'POST',
        });
      },
      demote: (id: number): Promise<void> => {
        return request<void>(`/admin/users/${id}/demote`, {
          method: 'POST',
        });
      },
      delete: (id: number): Promise<void> => {
        return request<void>(`/admin/users/${id}`, {
          method: 'DELETE',
        });
      },
    },
  },
};
