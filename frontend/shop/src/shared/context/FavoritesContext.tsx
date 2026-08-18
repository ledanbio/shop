import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { api } from '../api/client';
import { useAuth } from './AuthContext';
import { useNotification } from './NotificationContext';
import type { FavoriteResponse, ProductResponse } from '../types';

interface FavoritesContextType {
  favorites: FavoriteResponse[];
  favoriteIds: Set<number>;
  isLoading: boolean;
  isFavorite: (productId: number) => boolean;
  toggleFavorite: (product: ProductResponse | FavoriteResponse) => Promise<void>;
  refreshFavorites: () => Promise<void>;
}

const FavoritesContext = createContext<FavoritesContextType | undefined>(undefined);

const LOCAL_FAVS_KEY = 'guest_favorites';

export const FavoritesProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAuthenticated } = useAuth();
  const { showNotification } = useNotification();
  const [favorites, setFavorites] = useState<FavoriteResponse[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(false);

  const favoriteIds = new Set(favorites.map((f) => f.productId));

  const loadGuestFavs = (): FavoriteResponse[] => {
    try {
      const raw = localStorage.getItem(LOCAL_FAVS_KEY);
      if (raw) return JSON.parse(raw);
    } catch {}
    return [];
  };

  const saveGuestFavs = (favs: FavoriteResponse[]) => {
    localStorage.setItem(LOCAL_FAVS_KEY, JSON.stringify(favs));
    setFavorites(favs);
  };

  const refreshFavorites = useCallback(async () => {
    if (isAuthenticated) {
      setIsLoading(true);
      try {
        const data = await api.favorites.getAll(0, 50);
        setFavorites(data.content || []);
      } catch {
        setFavorites([]);
      } finally {
        setIsLoading(false);
      }
    } else {
      setFavorites(loadGuestFavs());
    }
  }, [isAuthenticated]);

  useEffect(() => {
    refreshFavorites();
  }, [refreshFavorites]);

  const isFavorite = (productId: number) => {
    return favoriteIds.has(productId);
  };

  const toggleFavorite = async (product: ProductResponse | FavoriteResponse) => {
    const id = 'productId' in product ? product.productId : product.id;
    const name = product.name;
    const exists = isFavorite(id);

    if (isAuthenticated) {
      try {
        if (exists) {
          await api.favorites.remove(id);
          showNotification(`«${name}» удалён из избранного`, 'info');
        } else {
          await api.favorites.add(id);
          showNotification(`«${name}» добавлен в избранное`, 'success');
        }
        await refreshFavorites();
      } catch (err: any) {
        showNotification(err.message || 'Ошибка обновления избранного', 'error');
      }
    } else {
      let updated: FavoriteResponse[];
      if (exists) {
        updated = favorites.filter((f) => f.productId !== id);
        showNotification(`«${name}» удалён из избранного`, 'info');
      } else {
        const item: FavoriteResponse = {
          productId: id,
          name: product.name,
          price: product.price,
          imageUrl: product.imageUrl,
          categoryName: product.categoryName,
        };
        updated = [...favorites, item];
        showNotification(`«${name}» добавлен в избранное`, 'success');
      }
      saveGuestFavs(updated);
    }
  };

  return (
    <FavoritesContext.Provider
      value={{
        favorites,
        favoriteIds,
        isLoading,
        isFavorite,
        toggleFavorite,
        refreshFavorites,
      }}
    >
      {children}
    </FavoritesContext.Provider>
  );
};

export const useFavorites = () => {
  const ctx = useContext(FavoritesContext);
  if (!ctx) throw new Error('useFavorites must be used within FavoritesProvider');
  return ctx;
};
