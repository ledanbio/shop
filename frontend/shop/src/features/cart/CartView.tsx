import React, { useState } from 'react';
import { Trash2, Plus, Minus, ArrowRight, ShoppingBag, ShieldCheck, CreditCard } from 'lucide-react';
import { useCart } from '../../shared/context/CartContext';
import { useAuth } from '../../shared/context/AuthContext';
import { useNotification } from '../../shared/context/NotificationContext';
import { api } from '../../shared/api/client';
import { Modal } from '../../shared/ui/Modal';
import type { CreateOrderRequest } from '../../shared/types';

interface CartViewProps {
  onGoToCatalog: () => void;
  onGoToOrders: () => void;
}

export const CartView: React.FC<CartViewProps> = ({ onGoToCatalog, onGoToOrders }) => {
  const { cart, updateQuantity, removeFromCart, clearCart, refreshCart } = useCart();
  const { isAuthenticated, openAuthModal, profile } = useAuth();
  const { showNotification } = useNotification();

  const [isCheckoutOpen, setIsCheckoutOpen] = useState(false);
  const [deliveryAddress, setDeliveryAddress] = useState(profile?.phone || '');
  const [deliveryPhone, setDeliveryPhone] = useState(profile?.phone || '+7 (999) 000-00-00');
  const [paymentMethod, setPaymentMethod] = useState('CARD');
  const [comment, setComment] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleStartCheckout = () => {
    if (!isAuthenticated) {
      showNotification('Пожалуйста, войдите в аккаунт для оформления заказа', 'info');
      openAuthModal('login');
      return;
    }
    setIsCheckoutOpen(true);
  };

  const handleSubmitOrder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!deliveryAddress.trim()) {
      showNotification('Укажите адрес доставки', 'error');
      return;
    }
    if (!deliveryPhone.trim()) {
      showNotification('Укажите контактный телефон', 'error');
      return;
    }

    setIsSubmitting(true);
    try {
      const orderReq: CreateOrderRequest = {
        items: cart.items.map((i) => ({
          productId: i.productId,
          quantity: i.quantity,
        })),
        deliveryAddress,
        deliveryPhone,
        paymentMethod,
        comment: comment || undefined,
      };

      await api.orders.create(orderReq);
      showNotification('Заказ успешно оформлен!', 'success');
      setIsCheckoutOpen(false);
      await clearCart();
      await refreshCart();
      onGoToOrders();
    } catch (err: any) {
      showNotification(err.message || 'Ошибка оформления заказа', 'error');
    } finally {
      setIsSubmitting(false);
    }
  };

  if (cart.items.length === 0) {
    return (
      <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center max-w-xl mx-auto flex flex-col items-center">
        <div className="w-20 h-20 rounded-3xl bg-gray-50 border border-gray-100 flex items-center justify-center text-gray-400 mb-4">
          <ShoppingBag className="w-10 h-10" />
        </div>
        <h2 className="text-xl font-bold text-gray-900">Ваша корзина пуста</h2>
        <p className="text-xs text-gray-500 mt-2 max-w-xs leading-relaxed">
          В каталоге представлено множество инновационных решений и полезных сервисов.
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
    <div className="flex flex-col lg:flex-row gap-8 items-start">
      {/* Left: Cart Items List */}
      <div className="flex-1 w-full flex flex-col gap-4">
        <div className="flex items-center justify-between pb-2 border-b border-gray-200/80">
          <div className="flex items-center gap-2">
            <h2 className="text-lg font-bold text-gray-900">Корзина</h2>
            <span className="text-xs font-semibold bg-gray-100 text-gray-600 px-2.5 py-0.5 rounded-full">
              {cart.totalItems} позиций
            </span>
          </div>

          <button
            onClick={clearCart}
            className="text-xs text-gray-400 hover:text-rose-600 font-medium transition-colors cursor-pointer flex items-center gap-1"
          >
            <Trash2 className="w-3.5 h-3.5" />
            <span>Очистить корзину</span>
          </button>
        </div>

        <div className="flex flex-col gap-3">
          {cart.items.map((item) => (
            <div
              key={item.productId}
              className="bg-white rounded-3xl border border-gray-200/80 p-4 shadow-2xs flex flex-col sm:flex-row sm:items-center justify-between gap-4"
            >
              <div className="flex items-center gap-3">
                <div className="w-14 h-14 rounded-2xl bg-gray-50 border border-gray-100 flex items-center justify-center overflow-hidden shrink-0">
                  {item.productImageUrl ? (
                    <img
                      src={item.productImageUrl}
                      alt={item.productName}
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <span className="text-xs font-bold text-gray-700 uppercase">
                      {item.productName.substring(0, 2)}
                    </span>
                  )}
                </div>

                <div className="flex flex-col">
                  <h3 className="text-sm font-bold text-gray-900 leading-snug">
                    {item.productName}
                  </h3>
                  <span className="text-xs text-gray-400 mt-0.5">
                    {Number(item.currentPrice).toLocaleString('ru-RU')} ₽ / шт.
                  </span>
                </div>
              </div>

              {/* Quantity Controls & Subtotal */}
              <div className="flex items-center justify-between sm:justify-end gap-6 pt-2 sm:pt-0 border-t sm:border-t-0 border-gray-50">
                <div className="flex items-center bg-gray-100 rounded-full p-1">
                  <button
                    onClick={() => updateQuantity(item.productId, item.quantity - 1)}
                    className="w-7 h-7 rounded-full bg-white text-gray-700 hover:bg-gray-200 flex items-center justify-center transition-colors cursor-pointer shadow-2xs"
                  >
                    <Minus className="w-3 h-3" />
                  </button>
                  <span className="w-9 text-center text-xs font-bold text-gray-800">
                    {item.quantity}
                  </span>
                  <button
                    onClick={() => updateQuantity(item.productId, item.quantity + 1)}
                    className="w-7 h-7 rounded-full bg-white text-gray-700 hover:bg-gray-200 flex items-center justify-center transition-colors cursor-pointer shadow-2xs"
                  >
                    <Plus className="w-3 h-3" />
                  </button>
                </div>

                <div className="text-right min-w-[90px]">
                  <span className="text-sm font-extrabold text-gray-900">
                    {Number(item.subtotal).toLocaleString('ru-RU')} ₽
                  </span>
                </div>

                <button
                  onClick={() => removeFromCart(item.productId)}
                  className="text-gray-400 hover:text-rose-500 p-1.5 transition-colors cursor-pointer"
                  title="Удалить"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Right: Order Summary */}
      <div className="w-full lg:w-80 bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex flex-col gap-4">
        <h3 className="text-base font-bold text-gray-900 pb-2 border-b border-gray-100">
          Итог заказа
        </h3>

        <div className="space-y-2 text-xs">
          <div className="flex justify-between text-gray-600">
            <span>Товары ({cart.totalItems} шт.)</span>
            <span>{Number(cart.totalAmount).toLocaleString('ru-RU')} ₽</span>
          </div>
          <div className="flex justify-between text-gray-600">
            <span>Доставка</span>
            <span className="text-emerald-600 font-semibold">Бесплатно</span>
          </div>
          <div className="flex justify-between text-gray-600">
            <span>Скидка</span>
            <span className="font-semibold">0 ₽</span>
          </div>
        </div>

        <div className="pt-3 border-t border-gray-100 flex justify-between items-baseline">
          <span className="text-sm font-bold text-gray-900">К оплате</span>
          <span className="text-xl font-black text-gray-900">
            {Number(cart.totalAmount).toLocaleString('ru-RU')} ₽
          </span>
        </div>

        <button
          onClick={handleStartCheckout}
          className="w-full py-3.5 rounded-full bg-black hover:bg-gray-800 text-white text-xs font-bold transition-all flex items-center justify-center gap-2 cursor-pointer shadow-xs"
        >
          <span>Оформить заказ</span>
          <ArrowRight className="w-4 h-4" />
        </button>

        <div className="pt-2 flex items-center gap-2 text-[11px] text-gray-400 justify-center">
          <ShieldCheck className="w-4 h-4 text-emerald-500" />
          <span>Безопасная оплата и гарантия возврата</span>
        </div>
      </div>

      {/* Checkout Modal */}
      <Modal
        isOpen={isCheckoutOpen}
        onClose={() => setIsCheckoutOpen(false)}
        title="Оформление заказа"
        maxWidth="max-w-md"
      >
        <form onSubmit={handleSubmitOrder} className="flex flex-col gap-4">
          <div>
            <label className="block text-xs font-bold text-gray-700 mb-1">
              Адрес доставки *
            </label>
            <input
              type="text"
              required
              placeholder="г. Москва, ул. Ленина, д. 10, кв. 5"
              value={deliveryAddress}
              onChange={(e) => setDeliveryAddress(e.target.value)}
              className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
            />
          </div>

          <div>
            <label className="block text-xs font-bold text-gray-700 mb-1">
              Телефон получателя *
            </label>
            <input
              type="tel"
              required
              placeholder="+7 (999) 123-45-67"
              value={deliveryPhone}
              onChange={(e) => setDeliveryPhone(e.target.value)}
              className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
            />
          </div>

          <div>
            <label className="block text-xs font-bold text-gray-700 mb-1">
              Способ оплаты
            </label>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => setPaymentMethod('CARD')}
                className={`py-2.5 px-3 rounded-2xl border text-xs font-bold flex items-center justify-center gap-2 transition-colors cursor-pointer ${
                  paymentMethod === 'CARD'
                    ? 'bg-black text-white border-black'
                    : 'bg-white text-gray-700 border-gray-200'
                }`}
              >
                <CreditCard className="w-4 h-4" />
                <span>Картой онлайн</span>
              </button>

              <button
                type="button"
                onClick={() => setPaymentMethod('CASH')}
                className={`py-2.5 px-3 rounded-2xl border text-xs font-bold flex items-center justify-center gap-2 transition-colors cursor-pointer ${
                  paymentMethod === 'CASH'
                    ? 'bg-black text-white border-black'
                    : 'bg-white text-gray-700 border-gray-200'
                }`}
              >
                <span>При получении</span>
              </button>
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold text-gray-700 mb-1">
              Комментарий к заказу
            </label>
            <textarea
              placeholder="Позвонить перед доставкой..."
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              rows={2}
              className="w-full text-xs px-3.5 py-2 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white resize-none"
            />
          </div>

          <div className="pt-2 border-t border-gray-100 flex justify-between items-center text-xs">
            <span className="text-gray-500">Итого:</span>
            <span className="font-extrabold text-sm text-gray-900">
              {Number(cart.totalAmount).toLocaleString('ru-RU')} ₽
            </span>
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full py-3 rounded-full bg-black hover:bg-gray-800 text-white text-xs font-bold transition-all disabled:opacity-50 cursor-pointer shadow-xs"
          >
            {isSubmitting ? 'Оформление...' : 'Подтвердить и заказать'}
          </button>
        </form>
      </Modal>
    </div>
  );
};
