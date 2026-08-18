import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../../../shared/api/client';
import type { CategoryRequest, CategoryResponse } from '../../../shared/types';

export function useAdminCategories(onError: (message: string) => void) {
  const [categories, setCategories] = useState<CategoryResponse[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const onErrorRef = useRef(onError);

  useEffect(() => {
    onErrorRef.current = onError;
  }, [onError]);

  const load = useCallback(async () => {
    setIsLoading(true);
    try {
      const data = await api.admin.categories.getAll();
      setCategories(data || []);
    } catch (error: any) {
      onErrorRef.current?.(error.message || 'Ошибка загрузки категорий');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const save = async (id: number | null, body: CategoryRequest) => {
    if (id) {
      await api.admin.categories.update(id, body);
    } else {
      await api.admin.categories.create(body);
    }
    await load();
  };

  const remove = async (id: number) => {
    await api.admin.categories.delete(id);
    await load();
  };

  return { categories, isLoading, load, save, remove };
}
