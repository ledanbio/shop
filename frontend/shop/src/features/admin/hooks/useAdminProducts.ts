import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../../../shared/api/client';
import type { ProductRequest, ProductResponse } from '../../../shared/types';

export function useAdminProducts(onError: (message: string) => void) {
  const [products, setProducts] = useState<ProductResponse[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [search, setSearch] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [uploadingId, setUploadingId] = useState<number | null>(null);

  const onErrorRef = useRef(onError);
  useEffect(() => {
    onErrorRef.current = onError;
  }, [onError]);

  const load = useCallback(async () => {
    setIsLoading(true);
    try {
      const result = await api.admin.products.getAll({
        search: search.trim() || undefined,
        page,
        size: 15,
      });
      setProducts(result.content || []);
      setTotal(result.totalElements || 0);
      setTotalPages(result.totalPages || 1);
    } catch (error: any) {
      onErrorRef.current?.(error.message || 'Ошибка загрузки товаров');
    } finally {
      setIsLoading(false);
    }
  }, [page, search]);

  useEffect(() => {
    load();
  }, [load]);

  const save = async (id: number | null, body: ProductRequest) => {
    if (id) {
      await api.admin.products.update(id, body);
    } else {
      await api.admin.products.create(body);
    }
    await load();
  };

  const remove = async (id: number) => {
    await api.admin.products.delete(id);
    await load();
  };

  const restore = async (id: number) => {
    await api.admin.products.restore(id);
    await load();
  };

  const uploadImage = async (id: number, file: File) => {
    setUploadingId(id);
    try {
      await api.admin.products.uploadImage(id, file);
      await load();
    } finally {
      setUploadingId(null);
    }
  };

  return {
    products,
    total,
    page,
    setPage,
    totalPages,
    search,
    setSearch,
    isLoading,
    uploadingId,
    load,
    save,
    remove,
    restore,
    uploadImage,
  };
}
