import React from 'react';
import { GitCompare, Trash2, ArrowRight, Check, X } from 'lucide-react';
import { useComparison } from '../../shared/context/ComparisonContext';
import { useCart } from '../../shared/context/CartContext';
import type { ProductResponse } from '../../shared/types';

interface ComparisonViewProps {
  onGoToCatalog: () => void;
  onOpenDetails: (product: ProductResponse) => void;
}

export const ComparisonView: React.FC<ComparisonViewProps> = ({
  onGoToCatalog,
  onOpenDetails,
}) => {
  const { items, removeFromComparison, clearComparison } = useComparison();
  const { addToCart, cart } = useCart();

  if (items.length === 0) {
    return (
      <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center max-w-xl mx-auto flex flex-col items-center">
        <div className="w-20 h-20 rounded-3xl bg-gray-50 border border-gray-100 flex items-center justify-center text-gray-400 mb-4">
          <GitCompare className="w-10 h-10" />
        </div>
        <h2 className="text-xl font-bold text-gray-900">Список сравнения пуст</h2>
        <p className="text-xs text-gray-500 mt-2 max-w-xs leading-relaxed">
          Добавляйте товары в сравнение с помощью кнопки весов на карточках товаров для сопоставления их характеристик.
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

  // Collect all unique dynamic attribute keys across compared items
  const attributeKeys = Array.from(
    new Set(
      items.flatMap((item) => (item.attributes ? Object.keys(item.attributes) : []))
    )
  );

  return (
    <div className="flex flex-col gap-6">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-gray-200/80">
        <div className="flex items-center gap-2">
          <h2 className="text-lg font-bold text-gray-900">Сравнение товаров</h2>
          <span className="text-xs font-semibold bg-gray-100 text-gray-600 px-2.5 py-0.5 rounded-full">
            {items.length} / 4 товаров
          </span>
        </div>

        <button
          onClick={clearComparison}
          className="text-xs text-gray-400 hover:text-rose-600 font-medium transition-colors cursor-pointer flex items-center gap-1"
        >
          <Trash2 className="w-3.5 h-3.5" />
          <span>Очистить сравнение</span>
        </button>
      </div>

      {/* Comparison Grid Matrix */}
      <div className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs overflow-x-auto">
        <table className="w-full min-w-[650px] border-collapse text-xs">
          <thead>
            <tr className="border-b border-gray-100">
              <th className="w-48 text-left py-3 px-4 font-bold text-gray-400 uppercase tracking-wider">
                Товар
              </th>
              {items.map((item) => {
                const inCart = cart.items.some((i) => i.productId === item.id);
                return (
                  <th key={item.id} className="p-4 text-left align-top min-w-[200px]">
                    <div className="flex flex-col gap-3">
                      <div className="relative w-full h-32 rounded-2xl bg-gray-50 border border-gray-100 flex items-center justify-center p-2 overflow-hidden">
                        <button
                          onClick={() => removeFromComparison(item.id)}
                          className="absolute top-2 right-2 w-6 h-6 rounded-full bg-white/90 text-gray-400 hover:text-rose-500 flex items-center justify-center shadow-xs cursor-pointer"
                          title="Удалить"
                        >
                          <X className="w-3.5 h-3.5" />
                        </button>
                        {item.imageUrl ? (
                          <img
                            src={item.imageUrl}
                            alt={item.name}
                            className="max-h-full max-w-full object-contain"
                          />
                        ) : (
                          <span className="text-xs font-bold text-gray-700">
                            {item.name.substring(0, 2).toUpperCase()}
                          </span>
                        )}
                      </div>

                      <div>
                        <h4
                          onClick={() => onOpenDetails(item)}
                          className="font-bold text-gray-900 line-clamp-1 hover:text-indigo-600 cursor-pointer"
                        >
                          {item.name}
                        </h4>
                        <span className="text-sm font-black text-gray-900 mt-1 block">
                          {Number(item.price).toLocaleString('ru-RU')} ₽
                        </span>
                      </div>

                      <button
                        onClick={() => addToCart(item, 1)}
                        className={`w-full py-2 px-3 rounded-full text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
                          inCart
                            ? 'bg-emerald-600 text-white'
                            : 'bg-black text-white hover:bg-gray-800'
                        }`}
                      >
                        {inCart ? (
                          <>
                            <Check className="w-3.5 h-3.5" />
                            <span>В корзине</span>
                          </>
                        ) : (
                          <>
                            <ArrowRight className="w-3.5 h-3.5" />
                            <span>В корзину</span>
                          </>
                        )}
                      </button>
                    </div>
                  </th>
                );
              })}
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {/* Category */}
            <tr>
              <td className="py-3 px-4 font-bold text-gray-500 bg-gray-50/50">Категория</td>
              {items.map((item) => (
                <td key={item.id} className="py-3 px-4 text-gray-800 font-medium">
                  {item.categoryName || '—'}
                </td>
              ))}
            </tr>

            {/* Brand */}
            <tr>
              <td className="py-3 px-4 font-bold text-gray-500 bg-gray-50/50">Бренд</td>
              {items.map((item) => (
                <td key={item.id} className="py-3 px-4 text-gray-800 font-medium">
                  {item.brand || '—'}
                </td>
              ))}
            </tr>

            {/* Model */}
            <tr>
              <td className="py-3 px-4 font-bold text-gray-500 bg-gray-50/50">Модель</td>
              {items.map((item) => (
                <td key={item.id} className="py-3 px-4 text-gray-800 font-medium">
                  {item.model || '—'}
                </td>
              ))}
            </tr>

            {/* Warranty */}
            <tr>
              <td className="py-3 px-4 font-bold text-gray-500 bg-gray-50/50">Гарантия</td>
              {items.map((item) => (
                <td key={item.id} className="py-3 px-4 text-gray-800 font-medium">
                  {item.warrantyMonths ? `${item.warrantyMonths} мес.` : '—'}
                </td>
              ))}
            </tr>

            {/* Country of Origin */}
            <tr>
              <td className="py-3 px-4 font-bold text-gray-500 bg-gray-50/50">Страна</td>
              {items.map((item) => (
                <td key={item.id} className="py-3 px-4 text-gray-800 font-medium">
                  {item.countryOfOrigin || '—'}
                </td>
              ))}
            </tr>

            {/* Stock */}
            <tr>
              <td className="py-3 px-4 font-bold text-gray-500 bg-gray-50/50">Остаток</td>
              {items.map((item) => (
                <td key={item.id} className="py-3 px-4 text-gray-800 font-medium">
                  {item.stockQuantity > 0 ? (
                    <span className="text-emerald-600 font-bold">{item.stockQuantity} шт.</span>
                  ) : (
                    <span className="text-rose-500 font-bold">Нет на складе</span>
                  )}
                </td>
              ))}
            </tr>

            {/* Dynamic Attributes */}
            {attributeKeys.map((key) => (
              <tr key={key}>
                <td className="py-3 px-4 font-bold text-gray-500 bg-gray-50/50 capitalize">
                  {key}
                </td>
                {items.map((item) => (
                  <td key={item.id} className="py-3 px-4 text-gray-800 font-medium">
                    {item.attributes && item.attributes[key] !== undefined
                      ? String(item.attributes[key])
                      : '—'}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
