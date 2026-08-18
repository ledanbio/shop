import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../../../shared/api/client';
import type { OrderResponse, OrderStatus } from '../../../shared/types';

export function useAdminOrders(onError: (message: string) => void) {
  const [orders, setOrders] = useState<OrderResponse[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [isLoading, setIsLoading] = useState(false);
  const onErrorRef = useRef(onError);

  useEffect(() => {
    onErrorRef.current = onError;
  }, [onError]);

  const load = useCallback(async () => {
    setIsLoading(true);
    try {
      const result = await api.admin.orders.getAll(page, 15);
      setOrders(result.content || []);
      setTotal(result.totalElements || 0);
      setTotalPages(result.totalPages || 1);
    } catch (error: any) {
      onErrorRef.current?.(error.message || 'Ошибка загрузки заказов');
    } finally {
      setIsLoading(false);
    }
  }, [page]);

  useEffect(() => {
    load();
  }, [load]);

  const updateStatus = async (id: number, status: OrderStatus) => {
    await api.admin.orders.updateStatus(id, status);
    await load();
  };

  return { orders, total, page, setPage, totalPages, isLoading, load, updateStatus };
}
