import React from 'react';
import { Heart, ArrowRight, ShoppingBag } from 'lucide-react';
import { useFavorites } from '../../shared/context/FavoritesContext';
import { useCart } from '../../shared/context/CartContext';
import type { ProductResponse } from '../../shared/types';

interface FavoritesViewProps {
  onGoToCatalog: () => void;
  onOpenDetails: (product: ProductResponse) => void;
}

export const FavoritesView: React.FC<FavoritesViewProps> = ({
  onGoToCatalog,
  onOpenDetails,
}) => {
  const { favorites, toggleFavorite } = useFavorites();
  const { addToCart, cart } = useCart();

  if (favorites.length === 0) {
    return (
      <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center max-w-xl mx-auto flex flex-col items-center">
        <div className="w-20 h-20 rounded-3xl bg-rose-50 border border-rose-100 flex items-center justify-center text-rose-400 mb-4">
          <Heart className="w-10 h-10" />
        </div>
        <h2 className="text-xl font-bold text-gray-900">Список избранного пуст</h2>
        <p className="text-xs text-gray-500 mt-2 max-w-xs leading-relaxed">
          Нажмите на сердечко на карточке любого товара, чтобы сохранить его в избранное.
        </p>
        <button
          onClick={onGoToCatalog}
          className="mt-6 px-6 py-3 rounded-full bg-black text-white text-xs font-bold hover:bg-gray-800 transition-colors cursor-pointer flex items-center gap-2 shadow-xs"
        >
          <span>Перейти в каталог</span>
          <ArrowRight className="w-4 h-4" />
        </button>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between pb-3 border-b border-gray-200/80">
        <div className="flex items-center gap-2">
          <h2 className="text-lg font-bold text-gray-900">Избранные товары</h2>
          <span className="text-xs font-semibold bg-rose-50 text-rose-600 px-2.5 py-0.5 rounded-full border border-rose-200">
            {favorites.length}
          </span>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
        {favorites.map((fav) => {
          const inCart = cart.items.some((i) => i.productId === fav.productId);
          const asProduct: ProductResponse = {
            id: fav.productId,
            name: fav.name,
            price: fav.price,
            imageUrl: fav.imageUrl,
            categoryName: fav.categoryName,
            stockQuantity: 10,
          };

          return (
            <div
              key={fav.productId}
              className="bg-white rounded-3xl border border-gray-200/80 p-4 shadow-xs flex flex-col justify-between"
            >
              <div>
                <div className="w-full h-32 rounded-2xl bg-gray-50 border border-gray-100 flex items-center justify-center p-2 relative overflow-hidden">
                  <button
                    onClick={() => toggleFavorite(fav)}
                    className="absolute top-2 right-2 w-7 h-7 rounded-full bg-white shadow-xs flex items-center justify-center text-rose-500 hover:scale-110 transition-transform cursor-pointer"
                    title="Удалить из избранного"
                  >
                    <Heart className="w-4 h-4 fill-rose-500" />
                  </button>
                  {fav.imageUrl ? (
                    <img
                      src={fav.imageUrl}
                      alt={fav.name}
                      className="max-h-full max-w-full object-contain"
                    />
                  ) : (
                    <span className="text-xs font-bold text-gray-700">
                      {fav.name.substring(0, 2).toUpperCase()}
                    </span>
                  )}
                </div>

                <div className="mt-3">
                  <span className="text-[10px] font-semibold text-indigo-600 bg-indigo-50 px-2 py-0.5 rounded-md">
                    {fav.categoryName || 'Категория'}
                  </span>
                  <h4
                    onClick={() => onOpenDetails(asProduct)}
                    className="text-xs font-bold text-gray-900 mt-1 line-clamp-1 hover:text-indigo-600 cursor-pointer"
                  >
                    {fav.name}
                  </h4>
                  <span className="text-sm font-extrabold text-gray-900 mt-1 block">
                    {Number(fav.price).toLocaleString('ru-RU')} ₽
                  </span>
                </div>
              </div>

              <div className="mt-3 pt-2 border-t border-gray-100 flex items-center gap-2">
                <button
                  onClick={() => addToCart(asProduct, 1)}
                  className={`flex-1 py-2 px-3 rounded-full text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
                    inCart
                      ? 'bg-emerald-600 text-white'
                      : 'bg-black text-white hover:bg-gray-800'
                  }`}
                >
                  {inCart ? (
                    <span>В корзине</span>
                  ) : (
                    <>
                      <ShoppingBag className="w-3.5 h-3.5" />
                      <span>В корзину</span>
                    </>
                  )}
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
