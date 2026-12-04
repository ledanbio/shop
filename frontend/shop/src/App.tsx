import React, { useState, useEffect, useCallback, useMemo } from 'react';
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
  useNavigate,
  useSearchParams,
} from 'react-router-dom';
import { Header } from './shared/ui/Header';
import { TagChips } from './features/catalog/TagChips';
import { SidebarFilters } from './features/catalog/SidebarFilters';
import { ProductGrid } from './features/catalog/ProductGrid';
import { CategorySelectHub } from './features/catalog/CategorySelectHub';
import { ProductDetailModal } from './features/catalog/ProductDetailModal';
import { RecommendationsView } from './features/recommendations/RecommendationsView';
import { CartView } from './features/cart/CartView';
import { ComparisonView } from './features/comparison/ComparisonView';
import { OrdersView } from './features/orders/OrdersView';
import { FavoritesView } from './features/favorites/FavoritesView';
import { ProfileView } from './features/profile/ProfileView';
import { AdminView } from './features/admin';
import { ProductReviewsModal } from './features/reviews/ProductReviewsModal';
import { AuthModal } from './features/auth/AuthModal';

import { AuthProvider, useAuth } from './shared/context/AuthContext';
import { NotificationProvider } from './shared/context/NotificationContext';
import { CartProvider } from './shared/context/CartContext';
import { FavoritesProvider } from './shared/context/FavoritesContext';
import { ComparisonProvider } from './shared/context/ComparisonContext';

import { api } from './shared/api/client';
import type { ProductResponse, CategoryResponse, ProductFiltersResponse, Page } from './shared/types';
import { FolderTree } from 'lucide-react';

const CatalogPage: React.FC<{
  categories: CategoryResponse[];
  isLoadingCategories: boolean;
  onOpenReviews: (product: ProductResponse) => void;
  onOpenDetails: (product: ProductResponse) => void;
}> = ({ categories, isLoadingCategories, onOpenReviews, onOpenDetails }) => {
  const [searchParams, setSearchParams] = useSearchParams();

  // Read URL state safely as primitives
  const categoryParam = searchParams.get('category');
  const selectedCategoryId = categoryParam ? Number(categoryParam) : null;
  const searchQuery = searchParams.get('search') || '';
  const sortBy = searchParams.get('sort') || '';
  const brandsParam = searchParams.get('brands') || '';
  const selectedAttribute = searchParams.get('attribute') || null;
  const minPriceParam = searchParams.get('minPrice');
  const minPrice = minPriceParam ? Number(minPriceParam) : '';
  const maxPriceParam = searchParams.get('maxPrice');
  const maxPrice = maxPriceParam ? Number(maxPriceParam) : '';
  const inStockOnly = searchParams.get('inStock') === 'true';
  const onSaleOnly = searchParams.get('onSale') === 'true';
  const pageParam = searchParams.get('page');
  const page = pageParam ? Number(pageParam) : 0;
  const pageSize = 12;

  // Memoize brands array so it does not change reference on every render
  const selectedBrands = useMemo(
    () => (brandsParam ? brandsParam.split(',').filter(Boolean) : []),
    [brandsParam]
  );

  const [activeTag, setActiveTag] = useState<string | null>(null);
  const [filtersData, setFiltersData] = useState<ProductFiltersResponse | null>(null);
  const [products, setProducts] = useState<ProductResponse[]>([]);
  const [totalElements, setTotalElements] = useState<number>(0);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [isLoadingProducts, setIsLoadingProducts] = useState(false);
  const [showMobileSidebar, setShowMobileSidebar] = useState(false);

  // Helper to update search params
  const updateParams = useCallback((newParams: Record<string, string | null | undefined>) => {
    setSearchParams((prev) => {
      const updated = new URLSearchParams(prev);
      Object.entries(newParams).forEach(([k, v]) => {
        if (v === null || v === undefined || v === '') {
          updated.delete(k);
        } else {
          updated.set(k, v);
        }
      });
      return updated;
    });
  }, [setSearchParams]);

  // Load Filters from backend /api/v1/products/filters only when categoryId changes
  useEffect(() => {
    let isMounted = true;
    const fetchFilters = async () => {
      try {
        const res = await api.products.getFilters(selectedCategoryId ?? undefined);
        if (isMounted) setFiltersData(res);
      } catch {
        if (isMounted) setFiltersData(null);
      }
    };
    fetchFilters();
    return () => {
      isMounted = false;
    };
  }, [selectedCategoryId]);

  // Load Products with real filter params from backend
  useEffect(() => {
    let isMounted = true;
    const fetchProducts = async () => {
      setIsLoadingProducts(true);
      try {
        const res: Page<ProductResponse> = await api.products.getAll({
          search: searchQuery.trim() || undefined,
          categoryId: selectedCategoryId ?? undefined,
          brands: brandsParam || undefined,
          attribute: selectedAttribute || undefined,
          minPrice: minPrice !== '' ? Number(minPrice) : undefined,
          maxPrice: maxPrice !== '' ? Number(maxPrice) : undefined,
          sortBy: sortBy || undefined,
          page,
          size: pageSize,
        });

        if (isMounted) {
          if (res && res.content) {
            let items = res.content;
            if (inStockOnly) items = items.filter((p) => p.stockQuantity > 0);
            if (onSaleOnly) items = items.filter((p) => p.isOnSale || (p.oldPrice && p.oldPrice > p.price));

            setProducts(items);
            setTotalElements(res.totalElements);
            setTotalPages(res.totalPages || 1);
          } else {
            setProducts([]);
            setTotalElements(0);
            setTotalPages(1);
          }
        }
      } catch {
        if (isMounted) {
          setProducts([]);
          setTotalElements(0);
          setTotalPages(1);
        }
      } finally {
        if (isMounted) {
          setIsLoadingProducts(false);
        }
      }
    };

    fetchProducts();
    return () => {
      isMounted = false;
    };
  }, [
    searchQuery,
    selectedCategoryId,
    brandsParam,
    selectedAttribute,
    minPrice,
    maxPrice,
    inStockOnly,
    onSaleOnly,
    sortBy,
    page,
    pageSize,
  ]);

  const handleSelectCategory = (catId: number | null) => {
    updateParams({
      category: catId ? String(catId) : null,
      page: null,
      brands: null,
      attribute: null,
    });
  };

  const handleToggleBrand = (brand: string) => {
    const next = selectedBrands.includes(brand)
      ? selectedBrands.filter((b) => b !== brand)
      : [...selectedBrands, brand];
    updateParams({
      brands: next.length > 0 ? next.join(',') : null,
      page: null,
    });
  };

  const handleSelectTag = (tagId: string | null) => {
    setActiveTag(tagId);
    if (tagId === 'hot' || tagId === 'new') {
      updateParams({ sort: 'created_at', onSale: null, page: null });
    } else if (tagId === 'bestsellers') {
      updateParams({ sort: 'price_desc', page: null });
    } else if (tagId === 'popular' || tagId === 'pro') {
      updateParams({ onSale: 'true', page: null });
    } else {
      updateParams({ onSale: null, sort: null, page: null });
    }
  };

  const handleResetFilters = () => {
    setActiveTag(null);
    setSearchParams(new URLSearchParams());
  };

  const selectedCategoryName =
    selectedCategoryId !== null
      ? categories.find((c) => c.id === selectedCategoryId)?.name ||
        filtersData?.categories.find((c) => Number(c.value) === selectedCategoryId)?.label ||
        `Категория #${selectedCategoryId}`
      : null;

  // If no category is selected and user requested category hub or root catalog without filters
  const showCategoriesHub = searchParams.get('view') === 'categories';

  if (showCategoriesHub) {
    return (
      <div className="animate-in fade-in duration-200">
        <CategorySelectHub
          categories={categories}
          onSelectCategory={(catId) => {
            updateParams({
              view: null,
              category: catId ? String(catId) : null,
              page: null,
            });
          }}
          isLoading={isLoadingCategories}
        />
      </div>
    );
  }

  return (
    <div className="flex flex-col animate-in fade-in duration-200">
      {/* Top action row: Categories Hub toggle button & Active Category Indicator */}
      <div className="flex items-center justify-between mb-4 flex-wrap gap-2">
        <button
          onClick={() => updateParams({ view: 'categories' })}
          className="inline-flex items-center gap-2 text-xs font-bold bg-white text-gray-800 hover:text-black border border-gray-200/80 px-4 py-2 rounded-full shadow-2xs hover:border-gray-400 transition-colors cursor-pointer"
        >
          <FolderTree className="w-3.5 h-3.5 text-indigo-600" />
          <span>Все категории</span>
        </button>

        {selectedCategoryName && (
          <div className="flex items-center gap-2">
            <span className="text-xs text-gray-400 font-medium">Выбран раздел:</span>
            <span className="text-xs font-bold text-gray-900 bg-indigo-50 border border-indigo-200 text-indigo-700 px-3 py-1 rounded-full flex items-center gap-1.5">
              <span>{selectedCategoryName}</span>
              <button
                onClick={() => handleSelectCategory(null)}
                className="hover:text-black cursor-pointer font-bold ml-1"
                title="Сбросить категорию"
              >
                ×
              </button>
            </span>
          </div>
        )}
      </div>

      {/* Search and Horizontal Tag Chips */}
      <TagChips
        searchQuery={searchQuery}
        onSearchChange={(q) => updateParams({ search: q || null, page: null })}
        activeTag={activeTag}
        onSelectTag={handleSelectTag}
        onToggleSidebar={() => setShowMobileSidebar(!showMobileSidebar)}
      />

      {/* 2-Column Layout: Sidebar Filters + Products Grid */}
      <div className="flex flex-col lg:flex-row gap-6 items-start w-full">
        {/* Desktop & Mobile Sidebar */}
        <div className={`${showMobileSidebar ? 'block' : 'hidden'} lg:block w-full lg:w-64 shrink-0`}>
          <SidebarFilters
            filters={filtersData}
            selectedCategoryId={selectedCategoryId}
            onSelectCategory={handleSelectCategory}
            selectedBrands={selectedBrands}
            onToggleBrand={handleToggleBrand}
            minPrice={minPrice}
            maxPrice={maxPrice}
            onChangePrice={(min, max) =>
              updateParams({
                minPrice: min !== '' ? String(min) : null,
                maxPrice: max !== '' ? String(max) : null,
                page: null,
              })
            }
            selectedAttribute={selectedAttribute}
            onSelectAttribute={(attr) => updateParams({ attribute: attr, page: null })}
            inStockOnly={inStockOnly}
            onToggleInStock={(val) => updateParams({ inStock: val ? 'true' : null, page: null })}
            onSaleOnly={onSaleOnly}
            onToggleOnSale={(val) => updateParams({ onSale: val ? 'true' : null, page: null })}
            onReset={handleResetFilters}
          />
        </div>

        {/* Main Product Grid */}
        <ProductGrid
          products={products}
          totalElements={totalElements}
          currentPage={page}
          totalPages={totalPages}
          onPageChange={(p) => updateParams({ page: p > 0 ? String(p) : null })}
          sortBy={sortBy}
          onSortChange={(sort) => updateParams({ sort: sort || null, page: null })}
          isLoading={isLoadingProducts}
          onOpenReviews={onOpenReviews}
          onOpenDetails={onOpenDetails}
        />
      </div>
    </div>
  );
};

const AppRoutes: React.FC = () => {
  const navigate = useNavigate();
  const { isAdmin, isAuthenticated, isLoading } = useAuth();
  const [categories, setCategories] = useState<CategoryResponse[]>([]);
  const [isLoadingCategories, setIsLoadingCategories] = useState(false);

  // Modals state
  const [detailsProduct, setDetailsProduct] = useState<ProductResponse | null>(null);
  const [reviewsProduct, setReviewsProduct] = useState<ProductResponse | null>(null);
  const [reviewsOrderId, setReviewsOrderId] = useState<number | null>(null);

  useEffect(() => {
    let isMounted = true;
    const fetchCategories = async () => {
      setIsLoadingCategories(true);
      try {
        const list = await api.categories.getAll();
        if (isMounted) setCategories(list || []);
      } catch {
        if (isMounted) setCategories([]);
      } finally {
        if (isMounted) setIsLoadingCategories(false);
      }
    };
    fetchCategories();
    return () => {
      isMounted = false;
    };
  }, []);

  const handleOpenReviewsModal = (product: ProductResponse) => {
    setReviewsProduct(product);
    setReviewsOrderId(null);
  };

  const handleOpenOrderReview = (productId: number, orderId: number, productName: string) => {
    const dummy: ProductResponse = {
      id: productId,
      name: productName,
      price: 0,
      stockQuantity: 1,
    };
    setReviewsProduct(dummy);
    setReviewsOrderId(orderId);
  };

  return (
    <div className="min-h-screen bg-[#f2f4f7] flex flex-col font-sans text-gray-900 selection:bg-black selection:text-white">
      {/* Top Header with Route Navigation */}
      <Header />

      {/* Main Content Area perfectly aligned with header */}
      <main className="flex-1 max-w-[1560px] w-full mx-auto px-4 sm:px-6 lg:px-8 py-6">
        <Routes>
          <Route path="/" element={<Navigate to="/catalog" replace />} />
          <Route
            path="/catalog"
            element={
              <CatalogPage
                categories={categories}
                isLoadingCategories={isLoadingCategories}
                onOpenReviews={handleOpenReviewsModal}
                onOpenDetails={setDetailsProduct}
              />
            }
          />
          <Route
            path="/recommendations"
            element={
              <div className="animate-in fade-in duration-200">
                <RecommendationsView
                  onOpenReviews={handleOpenReviewsModal}
                  onOpenDetails={setDetailsProduct}
                  onGoToCatalog={() => navigate('/catalog')}
                />
              </div>
            }
          />
          <Route
            path="/cart"
            element={
              <div className="animate-in fade-in duration-200">
                <CartView
                  onGoToCatalog={() => navigate('/catalog')}
                  onGoToOrders={() => navigate('/orders')}
                />
              </div>
            }
          />
          <Route
            path="/compare"
            element={
              <div className="animate-in fade-in duration-200">
                <ComparisonView
                  onGoToCatalog={() => navigate('/catalog')}
                  onOpenDetails={setDetailsProduct}
                />
              </div>
            }
          />
          <Route
            path="/orders"
            element={
              <div className="animate-in fade-in duration-200">
                <OrdersView
                  onGoToCatalog={() => navigate('/catalog')}
                  onOpenReviewModal={handleOpenOrderReview}
                />
              </div>
            }
          />
          <Route
            path="/favorites"
            element={
              <div className="animate-in fade-in duration-200">
                <FavoritesView
                  onGoToCatalog={() => navigate('/catalog')}
                  onOpenDetails={setDetailsProduct}
                />
              </div>
            }
          />
          <Route
            path="/profile"
            element={
              <div className="animate-in fade-in duration-200">
                <ProfileView />
              </div>
            }
          />
          <Route
            path="/admin"
            element={isLoading ? (
              <div className="py-16 text-center text-gray-500" role="status">Проверка доступа…</div>
            ) : isAuthenticated && isAdmin ? (
              <div className="animate-in fade-in duration-200">
                <AdminView />
              </div>
            ) : (
              <Navigate to="/catalog" replace />
            )}
          />
          <Route path="*" element={<Navigate to="/catalog" replace />} />
        </Routes>

        {/* Floating Modals */}
        <ProductDetailModal
          product={detailsProduct}
          isOpen={!!detailsProduct}
          onClose={() => setDetailsProduct(null)}
          onOpenReviews={handleOpenReviewsModal}
        />

        <ProductReviewsModal
          product={reviewsProduct}
          isOpen={!!reviewsProduct}
          onClose={() => {
            setReviewsProduct(null);
            setReviewsOrderId(null);
          }}
          initialOrderId={reviewsOrderId}
        />

        <AuthModal />
      </main>

      {/* Footer */}
      <footer className="border-t border-gray-200/60 bg-white py-6 mt-12 text-center text-xs text-gray-400">
        <div className="max-w-[1560px] mx-auto px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <span className="font-bold text-gray-800">AI Agents Marketplace</span>
            <span>— Интеллектуальная витрина товаров</span>
          </div>
          <div>© {new Date().getFullYear()} Все права защищены.</div>
        </div>
      </footer>
    </div>
  );
};

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <NotificationProvider>
          <CartProvider>
            <FavoritesProvider>
              <ComparisonProvider>
                <AppRoutes />
              </ComparisonProvider>
            </FavoritesProvider>
          </CartProvider>
        </NotificationProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}
