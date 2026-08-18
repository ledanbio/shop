import React from 'react';
import { Star, Heart, GitCompare, ArrowRight, Check, ShieldCheck, Globe } from 'lucide-react';
import { Modal } from '../../shared/ui/Modal';
import type { ProductResponse } from '../../shared/types';
import { useCart } from '../../shared/context/CartContext';
import { useFavorites } from '../../shared/context/FavoritesContext';
import { useComparison } from '../../shared/context/ComparisonContext';

interface ProductDetailModalProps {
  product: ProductResponse | null;
  isOpen: boolean;
  onClose: () => void;
  onOpenReviews: (product: ProductResponse) => void;
}

export const ProductDetailModal: React.FC<ProductDetailModalProps> = ({
  product,
  isOpen,
  onClose,
  onOpenReviews,
}) => {
  const { addToCart, cart } = useCart();
  const { isFavorite, toggleFavorite } = useFavorites();
  const { isInComparison, toggleComparison } = useComparison();

  if (!product) return null;

  const favorite = isFavorite(product.id);
  const inComparison = isInComparison(product.id);
  const inCart = cart.items.some((i) => i.productId === product.id);

  const rating = product.ratingAverage != null ? Number(product.ratingAverage).toFixed(1) : '5.0';
  const reviewsLabel = product.reviewsCountLabel || (product.reviewsCount !== undefined ? String(product.reviewsCount) : '0');

  return (
    <Modal isOpen={isOpen} onClose={onClose} title={product.name} maxWidth="max-w-2xl">
      <div className="flex flex-col md:flex-row gap-6">
        {/* Left Image Banner Area */}
        <div className="w-full md:w-1/2 flex flex-col gap-3">
          <div className="w-full h-56 rounded-3xl bg-gradient-to-br from-gray-50 via-gray-100 to-slate-200 border border-gray-200/80 relative flex items-center justify-center p-4 overflow-hidden">
            {product.imageUrl ? (
              <img
                src={product.imageUrl}
                alt={product.name}
                className="max-h-full max-w-full object-contain rounded-xl"
              />
            ) : (
              <div className="w-20 h-20 rounded-3xl bg-white shadow-sm flex items-center justify-center font-bold text-2xl text-gray-800">
                {product.name.substring(0, 2).toUpperCase()}
              </div>
            )}

            {product.isOnSale && (
              <span className="absolute top-3 right-3 bg-rose-500 text-white text-[11px] font-bold px-2.5 py-0.5 rounded-full shadow-xs">
                Распродажа
              </span>
            )}
          </div>

          <div className="grid grid-cols-2 gap-2 text-xs text-gray-500">
            <div className="bg-gray-50 p-2.5 rounded-2xl border border-gray-100 flex items-center gap-2">
              <ShieldCheck className="w-4 h-4 text-emerald-600 shrink-0" />
              <span>Гарантия: {product.warrantyMonths ?? 12} мес.</span>
            </div>
            <div className="bg-gray-50 p-2.5 rounded-2xl border border-gray-100 flex items-center gap-2">
              <Globe className="w-4 h-4 text-indigo-600 shrink-0" />
              <span className="truncate">Страна: {product.countryOfOrigin ?? 'Global'}</span>
            </div>
          </div>
        </div>

        {/* Right Info Area */}
        <div className="w-full md:w-1/2 flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-indigo-600 bg-indigo-50 px-2.5 py-1 rounded-full">
                {product.categoryName || 'Общая категория'}
              </span>
              <button
                onClick={() => {
                  onClose();
                  onOpenReviews(product);
                }}
                className="flex items-center gap-1.5 text-xs font-bold text-amber-600 hover:underline cursor-pointer"
                title="Смотреть отзывы (/api/v1/products/{id}/reviews)"
              >
                <Star className="w-3.5 h-3.5 fill-amber-400 text-amber-400" />
                <span>{rating}</span>
                <span className="text-gray-400 font-normal">({reviewsLabel} отзывов)</span>
              </button>
            </div>

            <div className="mt-3 flex items-baseline gap-2">
              <span className="text-2xl font-black text-gray-900">
                {Number(product.price).toLocaleString('ru-RU')} ₽
              </span>
              {product.oldPrice && product.oldPrice > product.price && (
                <span className="text-sm text-gray-400 line-through">
                  {Number(product.oldPrice).toLocaleString('ru-RU')} ₽
                </span>
              )}
            </div>

            <p className="mt-3 text-xs text-gray-600 leading-relaxed max-h-32 overflow-y-auto">
              {product.description ||
                'Высокотехнологичный продукт с гарантией производителя. Соответствует мировым стандартам качества.'}
            </p>

            {/* Specifications / Attributes Table */}
            <div className="mt-4 border-t border-gray-100 pt-3">
              <h4 className="text-xs font-bold text-gray-900 mb-2">Характеристики</h4>
              <div className="space-y-1.5 text-xs">
                {product.brand && (
                  <div className="flex justify-between text-gray-600">
                    <span className="text-gray-400">Бренд</span>
                    <span className="font-semibold text-gray-800">{product.brand}</span>
                  </div>
                )}
                {product.model && (
                  <div className="flex justify-between text-gray-600">
                    <span className="text-gray-400">Модель</span>
                    <span className="font-semibold text-gray-800">{product.model}</span>
                  </div>
                )}
                {product.sku && (
                  <div className="flex justify-between text-gray-600">
                    <span className="text-gray-400">Артикул (SKU)</span>
                    <span className="font-mono text-gray-700">{product.sku}</span>
                  </div>
                )}
                <div className="flex justify-between text-gray-600">
                  <span className="text-gray-400">Наличие на складе</span>
                  <span className="font-medium text-emerald-600">
                    {product.stockQuantity > 0 ? `${product.stockQuantity} шт.` : 'Под заказ'}
                  </span>
                </div>

                {/* Dynamic JSONB attributes */}
                {product.attributes &&
                  Object.entries(product.attributes).map(([key, val]) => (
                    <div key={key} className="flex justify-between text-gray-600">
                      <span className="text-gray-400 capitalize">{key}</span>
                      <span className="font-semibold text-gray-800">{String(val)}</span>
                    </div>
                  ))}
              </div>
            </div>
          </div>

          {/* Action Buttons */}
          <div className="mt-6 pt-3 border-t border-gray-100 flex items-center gap-2">
            <button
              onClick={() => addToCart(product, 1)}
              className={`flex-1 py-3 px-4 rounded-full text-xs font-bold flex items-center justify-center gap-2 transition-colors cursor-pointer shadow-xs ${
                inCart
                  ? 'bg-emerald-600 text-white hover:bg-emerald-700'
                  : 'bg-black text-white hover:bg-gray-800'
              }`}
            >
              {inCart ? (
                <>
                  <Check className="w-4 h-4 stroke-[3]" />
                  <span>В корзине</span>
                </>
              ) : (
                <>
                  <ArrowRight className="w-4 h-4" />
                  <span>Добавить в корзину</span>
                </>
              )}
            </button>

            <button
              onClick={() => toggleComparison(product)}
              className={`p-3 rounded-full border transition-colors cursor-pointer ${
                inComparison
                  ? 'bg-indigo-50 border-indigo-300 text-indigo-600'
                  : 'bg-white border-gray-200 text-gray-600 hover:border-gray-300'
              }`}
              title="Сравнить"
            >
              <GitCompare className="w-4 h-4" />
            </button>

            <button
              onClick={() => toggleFavorite(product)}
              className={`p-3 rounded-full border transition-colors cursor-pointer ${
                favorite
                  ? 'bg-rose-50 border-rose-300 text-rose-500'
                  : 'bg-white border-gray-200 text-gray-600 hover:border-gray-300'
              }`}
              title="В избранное"
            >
              <Heart className={`w-4 h-4 ${favorite ? 'fill-rose-500' : ''}`} />
            </button>
          </div>
        </div>
      </div>
    </Modal>
  );
};
