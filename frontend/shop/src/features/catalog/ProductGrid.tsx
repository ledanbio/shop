import React, { useState, useRef, useEffect } from 'react';
import { LayoutGrid, List, ChevronLeft, ChevronRight, ChevronDown } from 'lucide-react';
import { ProductCard } from '../../shared/ui/ProductCard';
import type { ProductResponse } from '../../shared/types';

interface ProductGridProps {
  products: ProductResponse[];
  totalElements: number;
  currentPage: number;
  totalPages: number;
  onPageChange: (page: number) => void;
  sortBy: string;
  onSortChange: (sort: string) => void;
  isLoading: boolean;
  onOpenReviews: (product: ProductResponse) => void;
  onOpenDetails: (product: ProductResponse) => void;
}

export const ProductGrid: React.FC<ProductGridProps> = ({
  products,
  totalElements,
  currentPage,
  totalPages,
  onPageChange,
  sortBy,
  onSortChange,
  isLoading,
  onOpenReviews,
  onOpenDetails,
}) => {
  const [viewMode, setViewMode] = useState<'grid' | 'list'>('grid');
  const [isSortOpen, setIsSortOpen] = useState(false);
  const sortDropdownRef = useRef<HTMLDivElement>(null);

  const sortOptions = [
    { value: '', label: 'Relevance' },
    { value: 'price_asc', label: 'Price: Low to High' },
    { value: 'price_desc', label: 'Price: High to Low' },
    { value: 'name', label: 'Name' },
    { value: 'created_at', label: 'Newest' },
  ];

  const currentSortOption = sortOptions.find((o) => o.value === sortBy) || sortOptions[0];

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (sortDropdownRef.current && !sortDropdownRef.current.contains(e.target as Node)) {
        setIsSortOpen(false);
      }
    };
    if (isSortOpen) {
      document.addEventListener('mousedown', handleClickOutside);
    }
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, [isSortOpen]);

  return (
    <div className="flex-1 flex flex-col min-w-0">
      {/* Grid Top Meta & Controls Header */}
      <div className="flex items-center justify-between mb-4 flex-wrap gap-3">
        {/* Total Count */}
        <div className="flex items-center gap-2">
          <span className="text-lg font-bold text-gray-900">
            {totalElements.toLocaleString()}
          </span>
          <span className="text-base text-gray-500 font-medium">Agents / Товаров</span>
        </div>

        {/* Right Sort & View Controls */}
        <div className="flex items-center gap-3">
          {/* Custom Styled Sort Dropdown matching user's photo */}
          <div ref={sortDropdownRef} className="relative">
            <button
              onClick={() => setIsSortOpen(!isSortOpen)}
              className="flex items-center gap-2 bg-white border border-gray-200/80 hover:border-gray-300 rounded-2xl px-3.5 py-1.5 shadow-2xs transition-colors cursor-pointer select-none"
            >
              <span className="text-xs text-gray-400 font-medium">Sort by:</span>
              <span className="text-xs font-bold text-gray-900">{currentSortOption.label}</span>
              <ChevronDown
                className={`w-3.5 h-3.5 text-gray-500 transition-transform duration-200 ${
                  isSortOpen ? 'rotate-180' : ''
                }`}
              />
            </button>

            {/* Floating Dropdown Menu */}
            {isSortOpen && (
              <div className="absolute right-0 top-full mt-1.5 w-48 bg-white rounded-2xl shadow-xl border border-gray-100 p-1.5 z-50 animate-in fade-in zoom-in-95 duration-150">
                <div className="flex flex-col gap-0.5">
                  {sortOptions.map((opt) => {
                    const isSelected = opt.value === sortBy;
                    return (
                      <button
                        key={opt.value}
                        onClick={() => {
                          onSortChange(opt.value);
                          setIsSortOpen(false);
                        }}
                        className={`text-left text-xs px-3 py-2 rounded-xl transition-colors font-medium cursor-pointer ${
                          isSelected
                            ? 'bg-[#2563eb] text-white font-semibold shadow-xs'
                            : 'text-gray-700 hover:bg-gray-100'
                        }`}
                      >
                        {opt.label}
                      </button>
                    );
                  })}
                </div>
              </div>
            )}
          </div>

          {/* Grid / List Switcher */}
          <div className="flex items-center bg-white border border-gray-200/80 rounded-2xl p-0.5 shadow-2xs">
            <button
              onClick={() => setViewMode('grid')}
              title="Сетка"
              className={`p-1.5 rounded-xl transition-colors cursor-pointer ${
                viewMode === 'grid'
                  ? 'bg-black text-white'
                  : 'text-gray-400 hover:text-black'
              }`}
            >
              <LayoutGrid className="w-4 h-4" />
            </button>
            <button
              onClick={() => setViewMode('list')}
              title="Список"
              className={`p-1.5 rounded-xl transition-colors cursor-pointer ${
                viewMode === 'list'
                  ? 'bg-black text-white'
                  : 'text-gray-400 hover:text-black'
              }`}
            >
              <List className="w-4 h-4" />
            </button>
          </div>
        </div>
      </div>

      {/* Loading Skeleton / State */}
      {isLoading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {[...Array(8)].map((_, i) => (
            <div
              key={i}
              className="bg-white rounded-3xl p-4 border border-gray-100 animate-pulse flex flex-col gap-3"
            >
              <div className="w-full h-28 bg-gray-100 rounded-2xl" />
              <div className="h-4 bg-gray-100 rounded w-3/4" />
              <div className="h-3 bg-gray-100 rounded w-full" />
              <div className="h-3 bg-gray-100 rounded w-2/3" />
              <div className="mt-4 h-8 bg-gray-100 rounded-full" />
            </div>
          ))}
        </div>
      ) : products.length === 0 ? (
        <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center flex flex-col items-center justify-center">
          <div className="w-16 h-16 rounded-3xl bg-gray-50 flex items-center justify-center text-gray-400 mb-3">
            <LayoutGrid className="w-8 h-8" />
          </div>
          <h3 className="text-base font-bold text-gray-900">Товары не найдены</h3>
          <p className="text-xs text-gray-500 mt-1 max-w-sm">
            Попробуйте изменить поисковый запрос или сбросить фильтры для отображения полного каталога.
          </p>
        </div>
      ) : (
        /* Products Grid / List */
        <div
          className={
            viewMode === 'grid'
              ? 'grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4'
              : 'flex flex-col gap-3'
          }
        >
          {products.map((product) => (
            <ProductCard
              key={product.id}
              product={product}
              onOpenReviews={onOpenReviews}
              onOpenDetails={onOpenDetails}
            />
          ))}
        </div>
      )}

      {/* Pagination Controls */}
      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2 mt-8 pb-8">
          <button
            disabled={currentPage === 0}
            onClick={() => onPageChange(currentPage - 1)}
            className="w-9 h-9 rounded-2xl bg-white border border-gray-200/80 flex items-center justify-center text-gray-600 hover:text-black disabled:opacity-40 disabled:cursor-not-allowed shadow-2xs transition-colors cursor-pointer"
          >
            <ChevronLeft className="w-4 h-4" />
          </button>

          {Array.from({ length: totalPages }, (_, idx) => {
            const isCurrent = currentPage === idx;
            if (
              idx === 0 ||
              idx === totalPages - 1 ||
              (idx >= currentPage - 1 && idx <= currentPage + 1)
            ) {
              return (
                <button
                  key={idx}
                  onClick={() => onPageChange(idx)}
                  className={`w-9 h-9 rounded-2xl text-xs font-bold transition-all shadow-2xs cursor-pointer ${
                    isCurrent
                      ? 'bg-black text-white'
                      : 'bg-white border border-gray-200/80 text-gray-700 hover:border-gray-400'
                  }`}
                >
                  {idx + 1}
                </button>
              );
            }
            if (idx === currentPage - 2 || idx === currentPage + 2) {
              return (
                <span key={idx} className="text-xs text-gray-400 px-1">
                  ...
                </span>
              );
            }
            return null;
          })}

          <button
            disabled={currentPage >= totalPages - 1}
            onClick={() => onPageChange(currentPage + 1)}
            className="w-9 h-9 rounded-2xl bg-white border border-gray-200/80 flex items-center justify-center text-gray-600 hover:text-black disabled:opacity-40 disabled:cursor-not-allowed shadow-2xs transition-colors cursor-pointer"
          >
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>
      )}
    </div>
  );
};
