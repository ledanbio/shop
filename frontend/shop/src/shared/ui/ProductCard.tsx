import React from 'react';
import { Star, Heart, GitCompare, ArrowRight, Check } from 'lucide-react';
import type { ProductResponse } from '../types';
import { useCart } from '../context/CartContext';
import { useFavorites } from '../context/FavoritesContext';
import { useComparison } from '../context/ComparisonContext';

interface ProductCardProps {
  product: ProductResponse;
  onOpenReviews?: (product: ProductResponse) => void;
  onOpenDetails?: (product: ProductResponse) => void;
}

export const ProductCard: React.FC<ProductCardProps> = ({
  product,
  onOpenReviews,
  onOpenDetails,
}) => {
  const { addToCart, cart } = useCart();
  const { isFavorite, toggleFavorite } = useFavorites();
  const { isInComparison, toggleComparison } = useComparison();

  const favorite = isFavorite(product.id);
  const inComparison = isInComparison(product.id);
  const inCart = cart.items.some((i) => i.productId === product.id);

  const rating = product.ratingAverage != null ? Number(product.ratingAverage).toFixed(1) : '5.0';
  const reviewCount = product.reviewsCountLabel || (product.reviewsCount !== undefined ? String(product.reviewsCount) : '0');
  const author = product.brand || 'Магазин';

  return (
    <div className="group bg-white rounded-3xl border border-gray-200/80 hover:border-gray-300 shadow-xs hover:shadow-md transition-all duration-200 flex flex-col p-4 relative overflow-hidden">
      {/* Top Graphic Card Banner */}
      <div className="w-full h-28 rounded-2xl bg-gradient-to-br from-gray-50 via-gray-100 to-slate-200 relative p-3 flex flex-col justify-between overflow-hidden border border-gray-100/80">
        {/* Background mesh/pattern decoration */}
        <div className="absolute inset-0 opacity-25 pointer-events-none bg-[radial-gradient(#94a3b8_1px,transparent_1px)] [background-size:12px_12px]" />

        {product.imageUrl && (
          <img
            src={product.imageUrl}
            alt={product.name}
            className="absolute inset-0 w-full h-full object-cover opacity-90 group-hover:scale-105 transition-transform duration-300"
            onError={(e) => {
              (e.target as HTMLElement).style.display = 'none';
            }}
          />
        )}

        {/* Product Category Tag Pill */}
        <div className="z-10 self-start mt-auto">
          <span className="text-[10px] font-medium text-gray-600 bg-white/90 px-2.5 py-0.5 rounded-md backdrop-blur-xs border border-gray-200/60 shadow-2xs">
            {product.categoryName || 'Товар'}
          </span>
        </div>
      </div>

      {/* Main Info */}
      <div className="pt-3 pb-2 flex-1 flex flex-col">
        <h3
          onClick={() => onOpenDetails?.(product)}
          className="text-sm font-bold text-gray-900 leading-snug line-clamp-1 hover:text-indigo-600 cursor-pointer transition-colors"
          title={product.name}
        >
          {product.name}
        </h3>

        <p className="text-xs text-gray-500 line-clamp-2 mt-1 leading-relaxed">
          {product.description ||
            'Надёжный товар высокого качества с официальной гарантией и быстрой доставкой.'}
        </p>

        {/* Price display */}
        <div className="mt-2.5 flex items-baseline gap-2">
          <span className="text-sm font-extrabold text-gray-900">
            {Number(product.price).toLocaleString('ru-RU')} ₽
          </span>
          {product.oldPrice && product.oldPrice > product.price && (
            <span className="text-xs text-gray-400 line-through">
              {Number(product.oldPrice).toLocaleString('ru-RU')} ₽
            </span>
          )}
        </div>

        {/* Rating & Author Row */}
        <div className="mt-2.5 pt-2 border-t border-gray-100 flex items-center justify-between text-xs">
          {/* Rating */}
          <button
            onClick={() => onOpenReviews?.(product)}
            className="flex items-center gap-1 text-gray-700 font-semibold hover:text-indigo-600 transition-colors cursor-pointer"
            title="Смотреть отзывы"
          >
            <Star className="w-3.5 h-3.5 fill-amber-400 text-amber-400" />
            <span>{rating}</span>
            <span className="text-gray-400 font-normal">({reviewCount})</span>
          </button>

          {/* Author/Brand */}
          <div className="flex items-center gap-1.5 text-gray-600 max-w-[110px] truncate" title={author}>
            <div className="w-4 h-4 rounded-full bg-indigo-100 text-indigo-700 text-[9px] font-bold flex items-center justify-center shrink-0">
              {author[0].toUpperCase()}
            </div>
            <span className="text-[11px] font-medium truncate">{author}</span>
          </div>
        </div>
      </div>

      {/* Bottom Action Footer with Cart and Secondary Quick Actions */}
      <div className="pt-2 border-t border-gray-100/80 flex items-center gap-1.5">
        <button
          onClick={() => addToCart(product, 1)}
          disabled={product.stockQuantity <= 0}
          className={`flex-1 py-2 px-3 rounded-full text-xs font-bold transition-all flex items-center justify-center gap-1.5 cursor-pointer shadow-xs ${
            product.stockQuantity <= 0
              ? 'bg-gray-100 text-gray-400 cursor-not-allowed border border-gray-200'
              : inCart
              ? 'bg-emerald-600 text-white hover:bg-emerald-700'
              : 'bg-black text-white hover:bg-gray-800'
          }`}
        >
          {product.stockQuantity <= 0 ? (
            <span>Нет в наличии</span>
          ) : inCart ? (
            <>
              <Check className="w-3.5 h-3.5" />
              <span>В корзине</span>
            </>
          ) : (
            <>
              <span>В корзину</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </>
          )}
        </button>

        {/* Favorite Icon Button */}
        <button
          onClick={() => toggleFavorite(product)}
          className={`w-8 h-8 rounded-full border flex items-center justify-center transition-colors cursor-pointer shrink-0 ${
            favorite
              ? 'bg-rose-50 border-rose-200 text-rose-500'
              : 'bg-white border-gray-200 text-gray-400 hover:text-gray-700 hover:border-gray-300'
          }`}
          title={favorite ? 'Удалить из избранного' : 'Добавить в избранное'}
        >
          <Heart className={`w-3.5 h-3.5 ${favorite ? 'fill-rose-500' : ''}`} />
        </button>

        {/* Compare Icon Button */}
        <button
          onClick={() => toggleComparison(product)}
          className={`w-8 h-8 rounded-full border flex items-center justify-center transition-colors cursor-pointer shrink-0 ${
            inComparison
              ? 'bg-indigo-50 border-indigo-200 text-indigo-600'
              : 'bg-white border-gray-200 text-gray-400 hover:text-gray-700 hover:border-gray-300'
          }`}
          title={inComparison ? 'Удалить из сравнения' : 'Сравнить товар'}
        >
          <GitCompare className="w-3.5 h-3.5" />
        </button>
      </div>
    </div>
  );
};
