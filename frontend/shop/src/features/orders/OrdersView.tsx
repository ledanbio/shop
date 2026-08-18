import React, { useEffect, useState } from 'react';
import { Package, Calendar, MapPin, Phone, CheckCircle2, XCircle, ArrowRight, Star } from 'lucide-react';
import { api } from '../../shared/api/client';
import { useAuth } from '../../shared/context/AuthContext';
import { useNotification } from '../../shared/context/NotificationContext';
import type { OrderResponse, OrderStatus } from '../../shared/types';

interface OrdersViewProps {
  onGoToCatalog: () => void;
  onOpenReviewModal: (productId: number, orderId: number, productName: string) => void;
}

export const OrdersView: React.FC<OrdersViewProps> = ({ onGoToCatalog, onOpenReviewModal }) => {
  const { isAuthenticated, openAuthModal } = useAuth();
  const { showNotification } = useNotification();
  const [orders, setOrders] = useState<OrderResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [cancellingId, setCancellingId] = useState<number | null>(null);

  const loadOrders = async () => {
    if (!isAuthenticated) {
      setIsLoading(false);
      return;
    }
    setIsLoading(true);
    try {
      const res = await api.orders.getMyOrders(0, 20);
      setOrders(res.content || []);
    } catch {
      setOrders([]);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    loadOrders();
  }, [isAuthenticated]);

  const handleCancelOrder = async (orderId: number) => {
    if (!confirm('Вы действительно хотите отменить заказ?')) return;
    setCancellingId(orderId);
    try {
      await api.orders.cancel(orderId);
      showNotification('Заказ успешно отменён', 'info');
      await loadOrders();
    } catch (err: any) {
      showNotification(err.message || 'Не удалось отменить заказ', 'error');
    } finally {
      setCancellingId(null);
    }
  };

  const getStatusBadge = (status: OrderStatus) => {
    switch (status) {
      case 'NEW':
        return <span className="bg-blue-50 text-blue-700 border border-blue-200 px-3 py-1 rounded-full text-xs font-bold">Новый</span>;
      case 'PAID':
        return <span className="bg-emerald-50 text-emerald-700 border border-emerald-200 px-3 py-1 rounded-full text-xs font-bold">Оплачен</span>;
      case 'PROCESSING':
        return <span className="bg-amber-50 text-amber-700 border border-amber-200 px-3 py-1 rounded-full text-xs font-bold">В обработке</span>;
      case 'SHIPPED':
        return <span className="bg-purple-50 text-purple-700 border border-purple-200 px-3 py-1 rounded-full text-xs font-bold">В пути</span>;
      case 'DELIVERED':
        return <span className="bg-green-50 text-green-700 border border-green-200 px-3 py-1 rounded-full text-xs font-bold flex items-center gap-1"><CheckCircle2 className="w-3.5 h-3.5" /> Доставлен</span>;
      case 'CANCELLED':
        return <span className="bg-rose-50 text-rose-700 border border-rose-200 px-3 py-1 rounded-full text-xs font-bold flex items-center gap-1"><XCircle className="w-3.5 h-3.5" /> Отменён</span>;
      default:
        return <span className="bg-gray-100 text-gray-700 px-3 py-1 rounded-full text-xs font-bold">{status}</span>;
    }
  };

  if (!isAuthenticated) {
    return (
      <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center max-w-xl mx-auto flex flex-col items-center">
        <div className="w-20 h-20 rounded-3xl bg-gray-50 border border-gray-100 flex items-center justify-center text-gray-400 mb-4">
          <Package className="w-10 h-10" />
        </div>
        <h2 className="text-xl font-bold text-gray-900">История заказов</h2>
        <p className="text-xs text-gray-500 mt-2 max-w-xs leading-relaxed">
          Войдите в личный кабинет, чтобы отслеживать оформленные заказы и оставлять отзывы.
        </p>
        <button
          onClick={() => openAuthModal('login')}
          className="mt-6 px-6 py-3 rounded-full bg-black text-white text-xs font-bold hover:bg-gray-800 transition-colors cursor-pointer shadow-xs"
        >
          Войти в аккаунт
        </button>
      </div>
    );
  }

  if (isLoading) {
    return (
      <div className="space-y-4 max-w-4xl mx-auto">
        {[...Array(3)].map((_, i) => (
          <div key={i} className="h-44 bg-white rounded-3xl border border-gray-100 animate-pulse" />
        ))}
      </div>
    );
  }

  if (orders.length === 0) {
    return (
      <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center max-w-xl mx-auto flex flex-col items-center">
        <div className="w-20 h-20 rounded-3xl bg-gray-50 border border-gray-100 flex items-center justify-center text-gray-400 mb-4">
          <Package className="w-10 h-10" />
        </div>
        <h2 className="text-xl font-bold text-gray-900">У вас пока нет заказов</h2>
        <p className="text-xs text-gray-500 mt-2 max-w-xs leading-relaxed">
          Оформите свой первый заказ в нашем маркетплейсе!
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
    <div className="max-w-4xl mx-auto flex flex-col gap-6">
      <div className="flex items-center justify-between pb-3 border-b border-gray-200/80">
        <div className="flex items-center gap-2">
          <h2 className="text-lg font-bold text-gray-900">Мои заказы</h2>
          <span className="text-xs font-semibold bg-gray-100 text-gray-600 px-2.5 py-0.5 rounded-full">
            {orders.length}
          </span>
        </div>
      </div>

      <div className="space-y-4">
        {orders.map((order) => {
          const canCancel = order.status === 'NEW' || order.status === 'PAID';
          const isDelivered = order.status === 'DELIVERED';

          return (
            <div
              key={order.id}
              className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex flex-col gap-5"
            >
              {/* Top row: Order number, date, status, cancel button */}
              <div className="flex items-center justify-between flex-wrap gap-3 pb-4 border-b border-gray-100">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-2xl bg-gray-100 flex items-center justify-center text-gray-800 font-bold text-sm">
                    #{order.id}
                  </div>
                  <div>
                    <h3 className="text-sm font-bold text-gray-900">Заказ №{order.id}</h3>
                    <div className="flex items-center gap-2 text-xs text-gray-400 mt-0.5">
                      <Calendar className="w-3.5 h-3.5" />
                      <span>{new Date(order.createdAt).toLocaleDateString('ru-RU')}</span>
                    </div>
                  </div>
                </div>

                <div className="flex items-center gap-3">
                  {getStatusBadge(order.status)}

                  {canCancel && (
                    <button
                      onClick={() => handleCancelOrder(order.id)}
                      disabled={cancellingId === order.id}
                      className="px-3 py-1 rounded-full border border-rose-200 text-rose-600 hover:bg-rose-50 text-xs font-semibold transition-colors cursor-pointer"
                    >
                      {cancellingId === order.id ? 'Отмена...' : 'Отменить заказ'}
                    </button>
                  )}
                </div>
              </div>

              {/* Items List */}
              <div className="divide-y divide-gray-50">
                {order.items.map((item, idx) => (
                  <div
                    key={idx}
                    className="py-3 flex items-center justify-between flex-wrap gap-3"
                  >
                    <div className="flex items-center gap-3">
                      <div className="w-12 h-12 rounded-2xl bg-gray-50 border border-gray-100 flex items-center justify-center overflow-hidden">
                        {item.productImageUrl ? (
                          <img
                            src={item.productImageUrl}
                            alt={item.productName}
                            className="w-full h-full object-cover"
                          />
                        ) : (
                          <span className="text-xs font-bold text-gray-700">
                            {item.productName.substring(0, 2).toUpperCase()}
                          </span>
                        )}
                      </div>

                      <div>
                        <h4 className="text-xs font-bold text-gray-900">{item.productName}</h4>
                        <span className="text-[11px] text-gray-500">
                          {Number(item.snapshotPrice).toLocaleString('ru-RU')} ₽ × {item.quantity} шт.
                        </span>
                      </div>
                    </div>

                    <div className="flex items-center gap-4">
                      <span className="text-xs font-extrabold text-gray-900">
                        {Number(item.subtotal).toLocaleString('ru-RU')} ₽
                      </span>

                      {/* Review button for delivered items */}
                      {isDelivered && (
                        <button
                          onClick={() =>
                            onOpenReviewModal(item.productId, order.id, item.productName)
                          }
                          className="px-3 py-1.5 rounded-full bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200 text-xs font-semibold flex items-center gap-1 transition-colors cursor-pointer shadow-2xs"
                        >
                          <Star className="w-3 h-3 fill-amber-500 text-amber-500" />
                          <span>Оставить отзыв</span>
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>

              {/* Footer info: Delivery address & Total */}
              <div className="pt-3 border-t border-gray-100 flex items-center justify-between flex-wrap gap-3 text-xs">
                <div className="flex items-center gap-4 text-gray-500">
                  <div className="flex items-center gap-1.5">
                    <MapPin className="w-3.5 h-3.5 text-gray-400" />
                    <span className="truncate max-w-xs">{order.deliveryAddress}</span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <Phone className="w-3.5 h-3.5 text-gray-400" />
                    <span>{order.deliveryPhone}</span>
                  </div>
                </div>

                <div className="flex items-baseline gap-2">
                  <span className="text-gray-500 font-medium">Сумма заказа:</span>
                  <span className="text-base font-black text-gray-900">
                    {Number(order.totalAmount).toLocaleString('ru-RU')} ₽
                  </span>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
