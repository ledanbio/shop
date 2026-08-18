import React, { useState } from 'react';
import { ChevronDown, ChevronUp, SlidersHorizontal, RotateCcw } from 'lucide-react';
import type { ProductFiltersResponse } from '../../shared/types';

interface SidebarFiltersProps {
  filters: ProductFiltersResponse | null;
  selectedCategoryId: number | null;
  onSelectCategory: (id: number | null) => void;
  selectedBrands: string[];
  onToggleBrand: (brand: string) => void;
  minPrice: number | '';
  maxPrice: number | '';
  onChangePrice: (min: number | '', max: number | '') => void;
  selectedAttribute: string | null; // format key:value
  onSelectAttribute: (attr: string | null) => void;
  inStockOnly: boolean;
  onToggleInStock: (val: boolean) => void;
  onSaleOnly: boolean;
  onToggleOnSale: (val: boolean) => void;
  onReset: () => void;
}

export const SidebarFilters: React.FC<SidebarFiltersProps> = ({
  filters,
  selectedCategoryId,
  onSelectCategory,
  selectedBrands,
  onToggleBrand,
  minPrice,
  maxPrice,
  onChangePrice,
  selectedAttribute,
  onSelectAttribute,
  inStockOnly,
  onToggleInStock,
  onSaleOnly,
  onToggleOnSale,
  onReset,
}) => {
  const [openSections, setOpenSections] = useState<Record<string, boolean>>({
    category: true,
    brand: true,
    price: true,
    attributes: true,
    status: true,
  });

  const toggleSection = (key: string) => {
    setOpenSections((prev) => ({ ...prev, [key]: !prev[key] }));
  };

  const categories = filters?.categories || [];
  const brands = filters?.brands || [];
  const attributes = filters?.attributes || [];
  const priceRange = filters?.price;

  return (
    <aside className="w-full lg:w-64 shrink-0 bg-white rounded-3xl border border-gray-200/80 p-5 shadow-xs flex flex-col gap-5">
      {/* Filters Title Header */}
      <div className="flex items-center justify-between pb-3 border-b border-gray-100">
        <div className="flex items-center gap-2">
          <SlidersHorizontal className="w-4 h-4 text-gray-900" />
          <h2 className="text-base font-bold text-gray-900">Фильтры</h2>
        </div>
        <button
          onClick={onReset}
          title="Сбросить все фильтры"
          className="text-xs font-semibold text-gray-400 hover:text-black flex items-center gap-1 transition-colors cursor-pointer"
        >
          <RotateCcw className="w-3 h-3" />
          <span>Сброс</span>
        </button>
      </div>

      {/* 1. Category Facets Section */}
      {categories.length > 0 && (
        <div className="flex flex-col gap-2">
          <button
            onClick={() => toggleSection('category')}
            className="flex items-center justify-between text-xs font-bold text-gray-900 uppercase tracking-wider py-1 cursor-pointer"
          >
            <span>Категории</span>
            {openSections.category ? (
              <ChevronUp className="w-4 h-4 text-gray-400" />
            ) : (
              <ChevronDown className="w-4 h-4 text-gray-400" />
            )}
          </button>

          {openSections.category && (
            <div className="flex flex-col gap-1.5 pt-1 pl-0.5 max-h-56 overflow-y-auto pr-1">
              <label
                onClick={() => onSelectCategory(null)}
                className="flex items-center justify-between text-xs text-gray-700 hover:text-black cursor-pointer py-1 px-1.5 rounded-lg hover:bg-gray-50 transition-colors"
              >
                <div className="flex items-center gap-2.5">
                  <input
                    type="checkbox"
                    checked={selectedCategoryId === null}
                    onChange={() => {}}
                    className="rounded border-gray-300 text-black focus:ring-black cursor-pointer"
                  />
                  <span className={selectedCategoryId === null ? 'font-bold text-black' : 'font-medium'}>
                    Все категории
                  </span>
                </div>
              </label>

              {categories.map((cat) => {
                const catId = Number(cat.value);
                const isSelected = selectedCategoryId === catId;
                return (
                  <label
                    key={cat.value}
                    onClick={() => onSelectCategory(isSelected ? null : catId)}
                    className="flex items-center justify-between text-xs text-gray-700 hover:text-black cursor-pointer py-1 px-1.5 rounded-lg hover:bg-gray-50 transition-colors"
                  >
                    <div className="flex items-center gap-2.5 max-w-[150px]">
                      <input
                        type="checkbox"
                        checked={isSelected}
                        onChange={() => {}}
                        className="rounded border-gray-300 text-black focus:ring-black cursor-pointer"
                      />
                      <span className={`truncate ${isSelected ? 'font-bold text-black' : 'font-medium'}`}>
                        {cat.label || cat.value}
                      </span>
                    </div>
                    <span className="text-[11px] text-gray-400 font-medium">{cat.count}</span>
                  </label>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* 2. Brand Facets Section */}
      {brands.length > 0 && (
        <div className="flex flex-col gap-2 pt-2 border-t border-gray-100">
          <button
            onClick={() => toggleSection('brand')}
            className="flex items-center justify-between text-xs font-bold text-gray-900 uppercase tracking-wider py-1 cursor-pointer"
          >
            <span>Бренды</span>
            {openSections.brand ? (
              <ChevronUp className="w-4 h-4 text-gray-400" />
            ) : (
              <ChevronDown className="w-4 h-4 text-gray-400" />
            )}
          </button>

          {openSections.brand && (
            <div className="flex flex-col gap-1.5 pt-1 pl-0.5 max-h-48 overflow-y-auto pr-1">
              {brands.map((b) => {
                const isChecked = selectedBrands.includes(b.value);
                return (
                  <label
                    key={b.value}
                    onClick={() => onToggleBrand(b.value)}
                    className="flex items-center justify-between text-xs text-gray-700 hover:text-black cursor-pointer py-1 px-1.5 rounded-lg hover:bg-gray-50 transition-colors"
                  >
                    <div className="flex items-center gap-2.5 max-w-[150px]">
                      <input
                        type="checkbox"
                        checked={isChecked}
                        onChange={() => {}}
                        className="rounded border-gray-300 text-black focus:ring-black cursor-pointer"
                      />
                      <span className={`truncate ${isChecked ? 'font-bold text-black' : 'font-medium'}`}>
                        {b.label || b.value}
                      </span>
                    </div>
                    <span className="text-[11px] text-gray-400 font-medium">{b.count}</span>
                  </label>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* 3. Price Range Section from Backend */}
      <div className="flex flex-col gap-2 pt-2 border-t border-gray-100">
        <button
          onClick={() => toggleSection('price')}
          className="flex items-center justify-between text-xs font-bold text-gray-900 uppercase tracking-wider py-1 cursor-pointer"
        >
          <span>Цена (₽)</span>
          {openSections.price ? (
            <ChevronUp className="w-4 h-4 text-gray-400" />
          ) : (
            <ChevronDown className="w-4 h-4 text-gray-400" />
          )}
        </button>

        {openSections.price && (
          <div className="flex flex-col gap-2 pt-1">
            <div className="flex items-center gap-2">
              <input
                type="number"
                placeholder={priceRange?.min !== undefined && priceRange.min !== null ? `От ${priceRange.min}` : 'От'}
                value={minPrice}
                onChange={(e) =>
                  onChangePrice(e.target.value === '' ? '' : Number(e.target.value), maxPrice)
                }
                className="w-full text-xs px-2.5 py-1.5 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black focus:bg-white"
              />
              <span className="text-gray-400 text-xs">—</span>
              <input
                type="number"
                placeholder={priceRange?.max !== undefined && priceRange.max !== null ? `До ${priceRange.max}` : 'До'}
                value={maxPrice}
                onChange={(e) =>
                  onChangePrice(minPrice, e.target.value === '' ? '' : Number(e.target.value))
                }
                className="w-full text-xs px-2.5 py-1.5 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black focus:bg-white"
              />
            </div>
          </div>
        )}
      </div>

      {/* 4. Dynamic Category JSONB Attributes */}
      {attributes.length > 0 && (
        <div className="flex flex-col gap-3 pt-2 border-t border-gray-100">
          <button
            onClick={() => toggleSection('attributes')}
            className="flex items-center justify-between text-xs font-bold text-gray-900 uppercase tracking-wider py-1 cursor-pointer"
          >
            <span>Характеристики</span>
            {openSections.attributes ? (
              <ChevronUp className="w-4 h-4 text-gray-400" />
            ) : (
              <ChevronDown className="w-4 h-4 text-gray-400" />
            )}
          </button>

          {openSections.attributes && (
            <div className="flex flex-col gap-3 pt-1">
              {attributes.map((attr) => (
                <div key={attr.key} className="flex flex-col gap-1.5 bg-gray-50/60 p-2.5 rounded-2xl border border-gray-100">
                  <span className="text-[11px] font-bold text-gray-800">
                    {attr.label || attr.key} {attr.unit ? `(${attr.unit})` : ''}
                  </span>

                  {attr.options && attr.options.length > 0 && (
                    <div className="flex flex-col gap-1">
                      {attr.options.map((opt) => {
                        const attrQuery = `${attr.key}:${opt.value}`;
                        const isSelected = selectedAttribute === attrQuery;
                        return (
                          <label
                            key={opt.value}
                            onClick={() => onSelectAttribute(isSelected ? null : attrQuery)}
                            className="flex items-center justify-between text-xs text-gray-700 hover:text-black cursor-pointer py-0.5 px-1 rounded hover:bg-gray-100 transition-colors"
                          >
                            <div className="flex items-center gap-2 max-w-[130px]">
                              <input
                                type="checkbox"
                                checked={isSelected}
                                onChange={() => {}}
                                className="rounded border-gray-300 text-black focus:ring-black cursor-pointer"
                              />
                              <span className={`truncate ${isSelected ? 'font-bold text-black' : 'font-medium'}`}>
                                {opt.label || opt.value}
                              </span>
                            </div>
                            <span className="text-[10px] text-gray-400">{opt.count}</span>
                          </label>
                        );
                      })}
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* 5. Availability & Discounts */}
      <div className="flex flex-col gap-2 pt-2 border-t border-gray-100">
        <button
          onClick={() => toggleSection('status')}
          className="flex items-center justify-between text-xs font-bold text-gray-900 uppercase tracking-wider py-1 cursor-pointer"
        >
          <span>Статус</span>
          {openSections.status ? (
            <ChevronUp className="w-4 h-4 text-gray-400" />
          ) : (
            <ChevronDown className="w-4 h-4 text-gray-400" />
          )}
        </button>

        {openSections.status && (
          <div className="flex flex-col gap-2 pt-1 pl-0.5 text-xs">
            <label
              onClick={() => onToggleInStock(!inStockOnly)}
              className="flex items-center gap-2.5 text-gray-700 hover:text-black cursor-pointer py-1 px-1.5 rounded-lg hover:bg-gray-50 transition-colors"
            >
              <input
                type="checkbox"
                checked={inStockOnly}
                onChange={() => {}}
                className="rounded border-gray-300 text-black focus:ring-black cursor-pointer"
              />
              <span className={inStockOnly ? 'font-bold text-black' : 'font-medium'}>
                Только в наличии
              </span>
            </label>

            <label
              onClick={() => onToggleOnSale(!onSaleOnly)}
              className="flex items-center gap-2.5 text-gray-700 hover:text-black cursor-pointer py-1 px-1.5 rounded-lg hover:bg-gray-50 transition-colors"
            >
              <input
                type="checkbox"
                checked={onSaleOnly}
                onChange={() => {}}
                className="rounded border-gray-300 text-black focus:ring-black cursor-pointer"
              />
              <span className={onSaleOnly ? 'font-bold text-black' : 'font-medium'}>
                Товары со скидкой
              </span>
            </label>
          </div>
        )}
      </div>
    </aside>
  );
};
