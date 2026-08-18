import React, { createContext, useContext, useState, useEffect } from 'react';
import { useNotification } from './NotificationContext';
import type { ProductResponse } from '../types';

interface ComparisonContextType {
  items: ProductResponse[];
  isInComparison: (productId: number) => boolean;
  toggleComparison: (product: ProductResponse) => void;
  removeFromComparison: (productId: number) => void;
  clearComparison: () => void;
  count: number;
}

const ComparisonContext = createContext<ComparisonContextType | undefined>(undefined);

const LOCAL_COMPARE_KEY = 'shop_compare_items';

export const ComparisonProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { showNotification } = useNotification();
  const [items, setItems] = useState<ProductResponse[]>([]);

  useEffect(() => {
    try {
      const raw = localStorage.getItem(LOCAL_COMPARE_KEY);
      if (raw) setItems(JSON.parse(raw));
    } catch {}
  }, []);

  const saveItems = (newItems: ProductResponse[]) => {
    localStorage.setItem(LOCAL_COMPARE_KEY, JSON.stringify(newItems));
    setItems(newItems);
  };

  const isInComparison = (productId: number) => {
    return items.some((i) => i.id === productId);
  };

  const toggleComparison = (product: ProductResponse) => {
    if (isInComparison(product.id)) {
      const filtered = items.filter((i) => i.id !== product.id);
      saveItems(filtered);
      showNotification(`«${product.name}» удалён из сравнения`, 'info');
    } else {
      if (items.length >= 4) {
        showNotification('Можно сравнивать не более 4 товаров одновременно', 'error');
        return;
      }
      const updated = [...items, product];
      saveItems(updated);
      showNotification(`«${product.name}» добавлен в сравнение`, 'success');
    }
  };

  const removeFromComparison = (productId: number) => {
    const filtered = items.filter((i) => i.id !== productId);
    saveItems(filtered);
    showNotification('Товар удалён из сравнения', 'info');
  };

  const clearComparison = () => {
    saveItems([]);
    showNotification('Список сравнения очищен', 'info');
  };

  return (
    <ComparisonContext.Provider
      value={{
        items,
        isInComparison,
        toggleComparison,
        removeFromComparison,
        clearComparison,
        count: items.length,
      }}
    >
      {children}
    </ComparisonContext.Provider>
  );
};

export const useComparison = () => {
  const ctx = useContext(ComparisonContext);
  if (!ctx) throw new Error('useComparison must be used within ComparisonProvider');
  return ctx;
};
