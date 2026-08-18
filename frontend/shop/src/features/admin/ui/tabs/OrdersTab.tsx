import React from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import type { OrderResponse, OrderStatus } from '../../../../shared/types';

interface OrdersTabProps {
  orders: OrderResponse[];
  page: number;
  totalPages: number;
  isLoading: boolean;
  onPageChange: (val: number) => void;
  onStatusChange: (orderId: number, status: OrderStatus) => void;
}

export const OrdersTab: React.FC<OrdersTabProps> = ({
  orders,
  page,
  totalPages,
  isLoading,
  onPageChange,
  onStatusChange,
}) => {
  return (
    <div className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex flex-col gap-4">
      <h2 className="text-base font-bold text-gray-900">Все заказы покупателей</h2>

      <div className="overflow-x-auto">
        <table className="w-full text-left text-xs border-collapse">
          <thead>
            <tr className="border-b border-gray-100 text-gray-400 uppercase tracking-wider font-bold">
              <th className="py-3 px-3">Заказ</th>
              <th className="py-3 px-3">Клиент</th>
              <th className="py-3 px-3">Сумма</th>
              <th className="py-3 px-3">Дата</th>
              <th className="py-3 px-3">Адрес / Телефон</th>
              <th className="py-3 px-3">Статус</th>
              <th className="py-3 px-3 text-right">Управление статусом</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {isLoading ? (
              <tr><td colSpan={7} className="py-8 text-center text-gray-400">Загрузка заказов...</td></tr>
            ) : orders.length === 0 ? (
              <tr><td colSpan={7} className="py-8 text-center text-gray-400">Заказов пока нет</td></tr>
            ) : (
              orders.map((o) => (
                <tr key={o.id} className="hover:bg-gray-50/70 transition-colors">
                  <td className="py-3 px-3 font-bold text-gray-900">#{o.id}</td>
                  <td className="py-3 px-3 text-gray-600">{o.userEmail}</td>
                  <td className="py-3 px-3 font-extrabold text-gray-900">
                    {Number(o.totalAmount).toLocaleString('ru-RU')} ₽
                  </td>
                  <td className="py-3 px-3 text-gray-400">
                    {new Date(o.createdAt).toLocaleDateString('ru-RU')}
                  </td>
                  <td className="py-3 px-3 text-gray-500 max-w-[180px] truncate">
                    {o.deliveryAddress} ({o.deliveryPhone})
                  </td>
                  <td className="py-3 px-3">
                    <span className="font-bold text-[10px] px-2 py-0.5 rounded-full border bg-gray-50">
                      {o.status}
                    </span>
                  </td>
                  <td className="py-3 px-3 text-right">
                    <select
                      value={o.status}
                      onChange={(e) => onStatusChange(o.id, e.target.value as OrderStatus)}
                      className="text-xs bg-gray-50 border border-gray-200 rounded-xl px-2 py-1 font-bold cursor-pointer focus:outline-none"
                    >
                      <option value="NEW">NEW (Новый)</option>
                      <option value="PAID">PAID (Оплачен)</option>
                      <option value="PROCESSING">PROCESSING (В обработке)</option>
                      <option value="SHIPPED">SHIPPED (Отправлен)</option>
                      <option value="DELIVERED">DELIVERED (Доставлен)</option>
                      <option value="CANCELLED">CANCELLED (Отменён)</option>
                    </select>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {totalPages > 1 && (
        <div className="flex items-center justify-between border-t border-gray-100 pt-3 text-xs">
          <span className="text-gray-400">Страница {page + 1} из {totalPages}</span>
          <div className="flex items-center gap-1">
            <button
              disabled={page === 0}
              onClick={() => onPageChange(page - 1)}
              className="p-1.5 rounded-lg border border-gray-200 disabled:opacity-40 cursor-pointer"
            >
              <ChevronLeft className="w-3.5 h-3.5" />
            </button>
            <button
              disabled={page >= totalPages - 1}
              onClick={() => onPageChange(page + 1)}
              className="p-1.5 rounded-lg border border-gray-200 disabled:opacity-40 cursor-pointer"
            >
              <ChevronRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
