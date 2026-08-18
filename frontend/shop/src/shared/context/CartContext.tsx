import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { api } from '../api/client';
import { useAuth } from './AuthContext';
import { useNotification } from './NotificationContext';
import type { CartResponse, CartItemDto, ProductResponse } from '../types';

interface CartContextType {
  cart: CartResponse;
  isLoading: boolean;
  addToCart: (product: ProductResponse, quantity?: number) => Promise<void>;
  updateQuantity: (productId: number, quantity: number) => Promise<void>;
  removeFromCart: (productId: number) => Promise<void>;
  clearCart: () => Promise<void>;
  refreshCart: () => Promise<void>;
  isCartOpen: boolean;
  setIsCartOpen: (open: boolean) => void;
}

const CartContext = createContext<CartContextType | undefined>(undefined);

const LOCAL_CART_KEY = 'guest_cart';

export const CartProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAuthenticated } = useAuth();
  const { showNotification } = useNotification();
  const [cart, setCart] = useState<CartResponse>({ items: [], totalItems: 0, totalAmount: 0 });
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [isCartOpen, setIsCartOpen] = useState<boolean>(false);

  // Load guest cart
  const loadGuestCart = (): CartResponse => {
    try {
      const raw = localStorage.getItem(LOCAL_CART_KEY);
      if (raw) return JSON.parse(raw);
    } catch {}
    return { items: [], totalItems: 0, totalAmount: 0 };
  };

  const saveGuestCart = (newCart: CartResponse) => {
    localStorage.setItem(LOCAL_CART_KEY, JSON.stringify(newCart));
    setCart(newCart);
  };

  const refreshCart = useCallback(async () => {
    if (isAuthenticated) {
      setIsLoading(true);
      try {
        const data = await api.cart.get();
        setCart(data);
      } catch (err: any) {
        // if empty or unauthorized, fallback
        setCart({ items: [], totalItems: 0, totalAmount: 0 });
      } finally {
        setIsLoading(false);
      }
    } else {
      setCart(loadGuestCart());
    }
  }, [isAuthenticated]);

  useEffect(() => {
    refreshCart();
  }, [refreshCart]);

  const addToCart = async (product: ProductResponse, quantity = 1) => {
    if (isAuthenticated) {
      try {
        await api.cart.addItem(product.id, quantity);
        await refreshCart();
        showNotification(`«${product.name}» добавлен в корзину`, 'success');
      } catch (err: any) {
        showNotification(err.message || 'Ошибка добавления в корзину', 'error');
      }
    } else {
      // Local cart
      const current = loadGuestCart();
      const existing = current.items.find((i) => i.productId === product.id);
      let updatedItems: CartItemDto[];

      if (existing) {
        updatedItems = current.items.map((i) =>
          i.productId === product.id
            ? {
                ...i,
                quantity: i.quantity + quantity,
                subtotal: (i.quantity + quantity) * i.currentPrice,
              }
            : i
        );
      } else {
        const newItem: CartItemDto = {
          productId: product.id,
          productName: product.name,
          productImageUrl: product.imageUrl,
          currentPrice: product.price,
          quantity: quantity,
          subtotal: product.price * quantity,
        };
        updatedItems = [...current.items, newItem];
      }

      const totalItems = updatedItems.reduce((acc, i) => acc + i.quantity, 0);
      const totalAmount = updatedItems.reduce((acc, i) => acc + i.subtotal, 0);
      saveGuestCart({ items: updatedItems, totalItems, totalAmount });
      showNotification(`«${product.name}» добавлен в корзину`, 'success');
    }
  };

  const updateQuantity = async (productId: number, quantity: number) => {
    if (quantity <= 0) {
      await removeFromCart(productId);
      return;
    }
    if (isAuthenticated) {
      try {
        await api.cart.updateItem(productId, quantity);
        await refreshCart();
      } catch (err: any) {
        showNotification(err.message || 'Ошибка изменения количества', 'error');
      }
    } else {
      const current = loadGuestCart();
      const updatedItems = current.items.map((i) =>
        i.productId === productId
          ? {
              ...i,
              quantity,
              subtotal: quantity * i.currentPrice,
            }
          : i
      );
      const totalItems = updatedItems.reduce((acc, i) => acc + i.quantity, 0);
      const totalAmount = updatedItems.reduce((acc, i) => acc + i.subtotal, 0);
      saveGuestCart({ items: updatedItems, totalItems, totalAmount });
    }
  };

  const removeFromCart = async (productId: number) => {
    if (isAuthenticated) {
      try {
        await api.cart.removeItem(productId);
        await refreshCart();
        showNotification('Товар удалён из корзины', 'info');
      } catch (err: any) {
        showNotification(err.message || 'Ошибка удаления товара', 'error');
      }
    } else {
      const current = loadGuestCart();
      const updatedItems = current.items.filter((i) => i.productId !== productId);
      const totalItems = updatedItems.reduce((acc, i) => acc + i.quantity, 0);
      const totalAmount = updatedItems.reduce((acc, i) => acc + i.subtotal, 0);
      saveGuestCart({ items: updatedItems, totalItems, totalAmount });
      showNotification('Товар удалён из корзины', 'info');
    }
  };

  const clearCart = async () => {
    if (isAuthenticated) {
      try {
        await api.cart.clear();
        await refreshCart();
        showNotification('Корзина очищена', 'info');
      } catch (err: any) {
        showNotification(err.message || 'Ошибка очистки корзины', 'error');
      }
    } else {
      saveGuestCart({ items: [], totalItems: 0, totalAmount: 0 });
      showNotification('Корзина очищена', 'info');
    }
  };

  return (
    <CartContext.Provider
      value={{
        cart,
        isLoading,
        addToCart,
        updateQuantity,
        removeFromCart,
        clearCart,
        refreshCart,
        isCartOpen,
        setIsCartOpen,
      }}
    >
      {children}
    </CartContext.Provider>
  );
};

export const useCart = () => {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used within CartProvider');
  return ctx;
};
