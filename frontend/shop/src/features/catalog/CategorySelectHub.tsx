import React, { useMemo } from 'react';
import {
  Laptop,
  Smartphone,
  Cpu,
  Tv,
  Headphones,
  ShoppingBag,
  Sparkles,
  ArrowRight,
  Boxes,
  FolderTree,
} from 'lucide-react';
import type { CategoryResponse } from '../../shared/types';

interface CategorySelectHubProps {
  categories: CategoryResponse[];
  onSelectCategory: (categoryId: number | null) => void;
  isLoading: boolean;
}

// Helper to determine parent group for arbitrary category names from backend
function getCategoryGroup(name: string): string {
  const n = name.toLowerCase();
  if (
    n.includes('компьют') ||
    n.includes('ноутбук') ||
    n.includes('пк') ||
    n.includes('комплектующ') ||
    n.includes('монитор') ||
    n.includes('сервер')
  ) {
    return 'Компьютерная техника';
  }
  if (
    n.includes('смартфон') ||
    n.includes('телефон') ||
    n.includes('гаджет') ||
    n.includes('часы') ||
    n.includes('планшет') ||
    n.includes('электрон')
  ) {
    return 'Электроника и гаджеты';
  }
  if (
    n.includes('аудио') ||
    n.includes('наушник') ||
    n.includes('тв') ||
    n.includes('телевизор') ||
    n.includes('видео') ||
    n.includes('звук') ||
    n.includes('колон')
  ) {
    return 'Аудио и ТВ техника';
  }
  if (
    n.includes('программ') ||
    n.includes('софт') ||
    n.includes('ai') ||
    n.includes('агент') ||
    n.includes('crm') ||
    n.includes('маркетинг') ||
    n.includes('marketing') ||
    n.includes('продаж') ||
    n.includes('sales')
  ) {
    return 'ПО и AI Решения';
  }
  return 'Каталог товаров';
}

function getCategoryIcon(name: string) {
  const n = name.toLowerCase();
  if (n.includes('ноут') || n.includes('компьют') || n.includes('пк')) return Laptop;
  if (n.includes('смарт') || n.includes('телефон')) return Smartphone;
  if (n.includes('аудио') || n.includes('наушник')) return Headphones;
  if (n.includes('тв') || n.includes('видео')) return Tv;
  if (n.includes('ai') || n.includes('агент') || n.includes('софт')) return Sparkles;
  if (n.includes('комплектующ') || n.includes('процессор')) return Cpu;
  return ShoppingBag;
}

export const CategorySelectHub: React.FC<CategorySelectHubProps> = ({
  categories,
  onSelectCategory,
  isLoading,
}) => {
  // Group categories into parent sections
  const groupedCategories = useMemo(() => {
    const map: Record<string, CategoryResponse[]> = {};
    for (const cat of categories) {
      const group = getCategoryGroup(cat.name);
      if (!map[group]) map[group] = [];
      map[group].push(cat);
    }
    return map;
  }, [categories]);

  const groupKeys = Object.keys(groupedCategories);

  return (
    <div className="flex flex-col gap-8 pb-12 animate-in fade-in duration-200">
      {/* Hero Welcome Header */}
      <div className="bg-gradient-to-r from-gray-900 via-slate-900 to-indigo-950 rounded-3xl p-8 md:p-10 text-white shadow-md relative overflow-hidden">
        <div className="absolute inset-0 opacity-20 pointer-events-none bg-[radial-gradient(#a5b4fc_1px,transparent_1px)] [background-size:16px_16px]" />

        <div className="relative z-10 max-w-2xl flex flex-col gap-3">
          <div className="inline-flex items-center gap-2 bg-white/10 border border-white/20 text-indigo-200 px-3.5 py-1 rounded-full text-xs font-semibold backdrop-blur-xs self-start">
            <FolderTree className="w-3.5 h-3.5 text-indigo-300" />
            <span>Выбор категории</span>
          </div>

          <h1 className="text-2xl md:text-3xl font-extrabold tracking-tight">
            Выберите категорию для перехода в каталог
          </h1>

          <p className="text-gray-300 text-xs sm:text-sm leading-relaxed">
            Все категории сгруппированы по направлениям. Выберите нужный раздел или откройте общий каталог со всеми товарами.
          </p>

          <div className="pt-2">
            <button
              onClick={() => onSelectCategory(null)}
              className="px-5 py-2.5 rounded-full bg-white text-black hover:bg-gray-100 font-bold text-xs flex items-center gap-2 transition-all cursor-pointer shadow-sm"
            >
              <Boxes className="w-4 h-4" />
              <span>Посмотреть все товары без фильтра</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* Loading Skeleton */}
      {isLoading ? (
        <div className="space-y-6">
          {[...Array(2)].map((_, idx) => (
            <div key={idx} className="space-y-3">
              <div className="h-6 w-48 bg-gray-200 rounded-lg animate-pulse" />
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
                {[...Array(3)].map((__, i) => (
                  <div key={i} className="h-28 bg-white rounded-3xl border border-gray-100 animate-pulse" />
                ))}
              </div>
            </div>
          ))}
        </div>
      ) : groupKeys.length === 0 ? (
        <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center flex flex-col items-center">
          <ShoppingBag className="w-12 h-12 text-gray-300 mb-3" />
          <h3 className="text-sm font-bold text-gray-800">Категории не найдены</h3>
          <p className="text-xs text-gray-500 mt-1">
            Вы можете сразу перейти к просмотру товаров.
          </p>
          <button
            onClick={() => onSelectCategory(null)}
            className="mt-4 px-5 py-2 rounded-full bg-black text-white text-xs font-bold hover:bg-gray-800 cursor-pointer"
          >
            В каталог
          </button>
        </div>
      ) : (
        /* Render Category Groups */
        <div className="space-y-8">
          {groupKeys.map((groupTitle) => {
            const list = groupedCategories[groupTitle];
            return (
              <section key={groupTitle} className="flex flex-col gap-4">
                <div className="flex items-center gap-2.5 pb-1 border-b border-gray-200/60">
                  <div className="w-2.5 h-2.5 rounded-full bg-indigo-600" />
                  <h2 className="text-base font-bold text-gray-900">{groupTitle}</h2>
                  <span className="text-xs text-gray-400 font-medium">({list.length})</span>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
                  {list.map((cat) => {
                    const Icon = getCategoryIcon(cat.name);
                    return (
                      <div
                        key={cat.id}
                        onClick={() => onSelectCategory(cat.id)}
                        className="group bg-white rounded-3xl border border-gray-200/80 hover:border-black p-5 shadow-xs hover:shadow-md transition-all duration-200 flex flex-col justify-between cursor-pointer"
                      >
                        <div className="flex items-start justify-between gap-3">
                          <div className="w-11 h-11 rounded-2xl bg-gray-50 border border-gray-100 group-hover:bg-black group-hover:text-white flex items-center justify-center text-gray-700 transition-colors">
                            <Icon className="w-5 h-5" />
                          </div>

                          {cat.productCount !== undefined && (
                            <span className="text-[11px] font-semibold text-gray-500 bg-gray-100 group-hover:bg-indigo-50 group-hover:text-indigo-600 px-2.5 py-0.5 rounded-full transition-colors">
                              {cat.productCount} шт.
                            </span>
                          )}
                        </div>

                        <div className="mt-4">
                          <h3 className="text-sm font-bold text-gray-900 group-hover:text-indigo-600 transition-colors">
                            {cat.name}
                          </h3>
                          <p className="text-xs text-gray-500 line-clamp-2 mt-1 leading-relaxed">
                            {cat.description ||
                              'Просмотр товаров и фильтрация по характеристикам данной категории.'}
                          </p>
                        </div>

                        <div className="mt-4 pt-3 border-t border-gray-100 flex items-center justify-between text-xs font-semibold text-gray-700 group-hover:text-black">
                          <span>Открыть каталог</span>
                          <ArrowRight className="w-3.5 h-3.5 group-hover:translate-x-1 transition-transform" />
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>
            );
          })}
        </div>
      )}
    </div>
  );
};
