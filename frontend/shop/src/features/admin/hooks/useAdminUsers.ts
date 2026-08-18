import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../../../shared/api/client';
import type { AdminUserResponse } from '../../../shared/types';

export function useAdminUsers(onError: (message: string) => void) {
  const [users, setUsers] = useState<AdminUserResponse[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const onErrorRef = useRef(onError);

  useEffect(() => {
    onErrorRef.current = onError;
  }, [onError]);

  const load = useCallback(async () => {
    setIsLoading(true);
    try {
      const list = await api.admin.users.getAll();
      setUsers(list || []);
    } catch (error: any) {
      onErrorRef.current?.(error.message || 'Ошибка загрузки пользователей');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const promote = async (id: number) => {
    await api.admin.users.promote(id);
    await load();
  };

  const demote = async (id: number) => {
    await api.admin.users.demote(id);
    await load();
  };

  const remove = async (id: number) => {
    await api.admin.users.delete(id);
    await load();
  };

  return { users, isLoading, load, promote, demote, remove };
}
