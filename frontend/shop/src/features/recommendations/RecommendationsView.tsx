import React, { useEffect, useState } from 'react';
import { Sparkles, Flame, Award, Zap, ArrowRight, Package } from 'lucide-react';
import { api } from '../../shared/api/client';
import { ProductCard } from '../../shared/ui/ProductCard';
import type { ProductResponse } from '../../shared/types';

interface RecommendationsViewProps {
  onOpenReviews: (product: ProductResponse) => void;
  onOpenDetails: (product: ProductResponse) => void;
  onGoToCatalog: () => void;
}

export const RecommendationsView: React.FC<RecommendationsViewProps> = ({
  onOpenReviews,
  onOpenDetails,
  onGoToCatalog,
}) => {
  const [featuredProducts, setFeaturedProducts] = useState<ProductResponse[]>([]);
  const [saleProducts, setSaleProducts] = useState<ProductResponse[]>([]);
  const [topProducts, setTopProducts] = useState<ProductResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    const loadRecommendations = async () => {
      setIsLoading(true);
      try {
        const [featuredRes, allRes] = await Promise.all([
          api.products.getAll({ size: 8, sortBy: 'created_at' }),
          api.products.getAll({ size: 12, sortBy: 'price_asc' }),
        ]);

        const all = allRes.content || [];
        setFeaturedProducts(featuredRes.content || []);
        setSaleProducts(all.filter((p) => p.isOnSale || (p.oldPrice && p.oldPrice > p.price)));
        setTopProducts(all.slice(0, 4));
      } catch {
        setFeaturedProducts([]);
        setSaleProducts([]);
        setTopProducts([]);
      } finally {
        setIsLoading(false);
      }
    };

    loadRecommendations();
  }, []);

  const hasAnyProducts =
    featuredProducts.length > 0 || saleProducts.length > 0 || topProducts.length > 0;

  return (
    <div className="flex flex-col gap-10">
      {/* Hero Spotlight Banner */}
      <div className="relative rounded-3xl overflow-hidden bg-gradient-to-r from-gray-900 via-indigo-950 to-slate-900 text-white p-8 md:p-12 shadow-md">
        <div className="absolute right-0 top-0 bottom-0 w-1/2 opacity-20 pointer-events-none bg-[radial-gradient(#818cf8_1px,transparent_1px)] [background-size:16px_16px]" />

        <div className="relative z-10 max-w-2xl flex flex-col gap-4">
          <div className="inline-flex items-center gap-2 bg-indigo-500/20 text-indigo-300 border border-indigo-400/30 px-3.5 py-1 rounded-full text-xs font-semibold backdrop-blur-xs self-start">
            <Sparkles className="w-3.5 h-3.5 text-indigo-400" />
            <span>AI Персонализация</span>
          </div>

          <h1 className="text-3xl md:text-4xl font-extrabold tracking-tight leading-tight">
            Интеллектуальные рекомендации для ваших задач
          </h1>

          <p className="text-gray-300 text-sm leading-relaxed">
            Мы подобрали лучшие решения и популярные товары на основе современных технологий и высоких оценок пользователей.
          </p>

          <div className="flex items-center gap-3 pt-2">
            <button
              onClick={onGoToCatalog}
              className="px-5 py-2.5 rounded-full bg-white text-gray-950 font-bold text-xs hover:bg-gray-100 transition-colors flex items-center gap-2 cursor-pointer shadow-sm"
            >
              <span>Смотреть весь каталог</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>

      {isLoading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {[...Array(4)].map((_, i) => (
            <div key={i} className="h-64 rounded-3xl bg-white border border-gray-100 animate-pulse" />
          ))}
        </div>
      ) : !hasAnyProducts ? (
        <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center flex flex-col items-center">
          <Package className="w-12 h-12 text-gray-300 mb-3" />
          <h3 className="text-sm font-bold text-gray-800">Товары пока не добавлены</h3>
          <p className="text-xs text-gray-500 mt-1">
            Как только товары появятся на складе, здесь отобразятся персональные рекомендации.
          </p>
        </div>
      ) : (
        <>
          {/* Section 1: Hot Right Now */}
          {featuredProducts.length > 0 && (
            <section className="flex flex-col gap-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <div className="w-8 h-8 rounded-xl bg-orange-100 text-orange-600 flex items-center justify-center">
                    <Flame className="w-4 h-4" />
                  </div>
                  <div>
                    <h2 className="text-lg font-bold text-gray-900">🔥 Hot Right Now</h2>
                    <p className="text-xs text-gray-500 font-medium">Самые свежие поступления</p>
                  </div>
                </div>

                <button
                  onClick={onGoToCatalog}
                  className="text-xs font-bold text-gray-600 hover:text-black flex items-center gap-1 cursor-pointer"
                >
                  Все товары <ArrowRight className="w-3 h-3" />
                </button>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                {featuredProducts.slice(0, 4).map((p) => (
                  <ProductCard
                    key={p.id}
                    product={p}
                    onOpenReviews={onOpenReviews}
                    onOpenDetails={onOpenDetails}
                  />
                ))}
              </div>
            </section>
          )}

          {/* Section 2: Special Deals & Sale */}
          {saleProducts.length > 0 && (
            <section className="flex flex-col gap-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <div className="w-8 h-8 rounded-xl bg-rose-100 text-rose-600 flex items-center justify-center">
                    <Zap className="w-4 h-4" />
                  </div>
                  <div>
                    <h2 className="text-lg font-bold text-gray-900">⚡ Лучшие предложения</h2>
                    <p className="text-xs text-gray-500 font-medium">Выгодные цены на популярные позиции</p>
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                {saleProducts.slice(0, 4).map((p) => (
                  <ProductCard
                    key={p.id}
                    product={p}
                    onOpenReviews={onOpenReviews}
                    onOpenDetails={onOpenDetails}
                  />
                ))}
              </div>
            </section>
          )}

          {/* Section 3: Highest Rated */}
          {topProducts.length > 0 && (
            <section className="flex flex-col gap-4 pb-8">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <div className="w-8 h-8 rounded-xl bg-amber-100 text-amber-600 flex items-center justify-center">
                    <Award className="w-4 h-4" />
                  </div>
                  <div>
                    <h2 className="text-lg font-bold text-gray-900">⭐ Выбор покупателей</h2>
                    <p className="text-xs text-gray-500 font-medium">Товары с высоким рейтингом</p>
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                {topProducts.map((p) => (
                  <ProductCard
                    key={p.id}
                    product={p}
                    onOpenReviews={onOpenReviews}
                    onOpenDetails={onOpenDetails}
                  />
                ))}
              </div>
            </section>
          )}
        </>
      )}
    </div>
  );
};
