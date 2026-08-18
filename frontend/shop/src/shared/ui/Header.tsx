import React, { useRef, useState, useEffect, useCallback } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import {
  Compass,
  ShoppingCart,
  GitCompare,
  Package,
  Sun,
  Bell,
  User,
  LogOut,
  Sparkles,
  Heart,
  Shield,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useComparison } from '../context/ComparisonContext';
import { useFavorites } from '../context/FavoritesContext';
import { useNotification } from '../context/NotificationContext';

export type NavTab = 'recommendations' | 'catalog' | 'cart' | 'compare' | 'orders' | 'favorites' | 'profile' | 'admin';

interface HeaderProps {
  onSelectTab?: (tab: NavTab) => void;
}

export const Header: React.FC<HeaderProps> = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { user, isAuthenticated, isAdmin, openAuthModal, logout } = useAuth();
  const { cart } = useCart();
  const { count: compareCount } = useComparison();
  const { favorites } = useFavorites();
  const { unreadCount, clearUnreadCount } = useNotification();
  const [isUserMenuOpen, setIsUserMenuOpen] = useState(false);

  // Determine active tab from URL pathname
  const pathname = location.pathname;
  let activeTab: NavTab = 'catalog';
  if (pathname.startsWith('/recommendations')) activeTab = 'recommendations';
  else if (pathname.startsWith('/cart')) activeTab = 'cart';
  else if (pathname.startsWith('/compare')) activeTab = 'compare';
  else if (pathname.startsWith('/orders')) activeTab = 'orders';
  else if (pathname.startsWith('/favorites')) activeTab = 'favorites';
  else if (pathname.startsWith('/profile')) activeTab = 'profile';
  else if (pathname.startsWith('/admin')) activeTab = 'admin';
  else if (pathname.startsWith('/catalog') || pathname === '/') activeTab = 'catalog';

  const navItems: { id: NavTab; path: string; label: string; icon: any; badge?: number }[] = [
    { id: 'recommendations', path: '/recommendations', label: 'Рекомендации', icon: Sparkles },
    { id: 'catalog', path: '/catalog', label: 'Каталог', icon: Compass },
    {
      id: 'cart',
      path: '/cart',
      label: 'Корзина',
      icon: ShoppingCart,
      badge: cart.totalItems > 0 ? cart.totalItems : undefined,
    },
    {
      id: 'compare',
      path: '/compare',
      label: 'Сравнение',
      icon: GitCompare,
      badge: compareCount > 0 ? compareCount : undefined,
    },
    { id: 'orders', path: '/orders', label: 'Заказы', icon: Package },
  ];

  // Animated Sliding Indicator for Header Tabs
  const [indicatorStyle, setIndicatorStyle] = useState<{ left: number; width: number }>({ left: 0, width: 0 });
  const navContainerRef = useRef<HTMLDivElement>(null);
  const tabRefs = useRef<Record<string, HTMLButtonElement | null>>({});

  const measureActiveTab = useCallback(() => {
    const currentTabEl = tabRefs.current[activeTab];
    const containerEl = navContainerRef.current;
    if (currentTabEl && containerEl) {
      const containerRect = containerEl.getBoundingClientRect();
      const tabRect = currentTabEl.getBoundingClientRect();
      setIndicatorStyle({
        left: tabRect.left - containerRect.left,
        width: tabRect.width,
      });
    } else {
      setIndicatorStyle({ left: 0, width: 0 });
    }
  }, [activeTab]);

  // Recalculate indicator position on route change, tab change, or when badges change
  useEffect(() => {
    measureActiveTab();
    const timer = setTimeout(measureActiveTab, 50);
    return () => clearTimeout(timer);
  }, [activeTab, location.pathname, cart.totalItems, compareCount, favorites.length, measureActiveTab]);

  // Attach ResizeObserver to keep indicator perfectly synchronized
  useEffect(() => {
    if (!navContainerRef.current || typeof ResizeObserver === 'undefined') return;

    const ro = new ResizeObserver(() => {
      measureActiveTab();
    });

    ro.observe(navContainerRef.current);
    Object.values(tabRefs.current).forEach((el) => {
      if (el) ro.observe(el);
    });

    return () => ro.disconnect();
  }, [measureActiveTab]);

  const handleNavigate = (path: string) => {
    navigate(path);
  };

  return (
    <header className="sticky top-0 z-40 bg-[#f2f4f7]/95 backdrop-blur-md border-b border-gray-200/70 px-4 sm:px-6 lg:px-8 py-3.5 transition-all">
      <div className="max-w-[1560px] mx-auto flex items-center justify-between gap-4">
        {/* Brand Logo & Name */}
        <div
          onClick={() => handleNavigate('/catalog')}
          className="flex items-center gap-3 cursor-pointer select-none group shrink-0"
        >
          <div className="w-9 h-9 rounded-xl bg-black text-white flex items-center justify-center shadow-sm group-hover:scale-105 transition-transform">
            <svg
              className="w-5 h-5"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <circle cx="12" cy="12" r="3" />
              <path d="M12 3v3" />
              <path d="M12 18v3" />
              <path d="m4.93 4.93 2.12 2.12" />
              <path d="m16.95 16.95 2.12 2.12" />
              <path d="M3 12h3" />
              <path d="M18 12h3" />
              <path d="m4.93 19.07 2.12-2.12" />
              <path d="m16.95 7.05 2.12-2.12" />
            </svg>
          </div>
          <div className="flex flex-col">
            <span className="font-bold text-base tracking-tight text-gray-900 leading-tight">
              AI Agents
            </span>
            <span className="text-[11px] text-gray-400 font-medium leading-none">
              Marketplace
            </span>
          </div>
        </div>

        {/* Center Animated Navigation Tabs */}
        <nav
          ref={navContainerRef}
          className="hidden md:flex relative items-center bg-white/80 border border-gray-200/80 p-1 rounded-full shadow-xs backdrop-blur-xs"
        >
          {/* Smooth Sliding Pill Indicator */}
          {indicatorStyle.width > 0 && (
            <div
              className="absolute top-1 bottom-1 bg-black rounded-full transition-all duration-200 ease-out shadow-sm pointer-events-none"
              style={{
                left: `${indicatorStyle.left}px`,
                width: `${indicatorStyle.width}px`,
              }}
            />
          )}

          {navItems.map((item) => {
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                ref={(el) => {
                  tabRefs.current[item.id] = el;
                }}
                onClick={() => handleNavigate(item.path)}
                className={`relative z-10 px-4 py-1.5 rounded-full text-xs font-semibold transition-colors duration-200 flex items-center gap-1.5 cursor-pointer select-none whitespace-nowrap ${
                  isActive
                    ? 'text-white'
                    : 'text-gray-600 hover:text-gray-950'
                }`}
              >
                <span>{item.label}</span>
                {item.badge !== undefined && (
                  <span
                    className={`inline-flex items-center justify-center min-w-[18px] h-[18px] px-1 text-[10px] font-bold rounded-full transition-colors ${
                      isActive
                        ? 'bg-white text-black'
                        : 'bg-rose-500 text-white'
                    }`}
                  >
                    {item.badge}
                  </span>
                )}
              </button>
            );
          })}
        </nav>

        {/* Right Controls: Favorites, Admin, Theme, Notifications, User */}
        <div className="flex items-center gap-2 shrink-0">
          {/* Admin quick button */}
          {isAdmin && (
            <button
              onClick={() => handleNavigate('/admin')}
              title="Админ-панель"
              className={`w-9 h-9 rounded-full border flex items-center justify-center transition-colors cursor-pointer shadow-2xs ${
                activeTab === 'admin'
                  ? 'bg-purple-600 text-white border-purple-600'
                  : 'bg-white border-gray-200/80 text-gray-700 hover:text-purple-600 hover:border-purple-300'
              }`}
            >
              <Shield className="w-4 h-4" />
            </button>
          )}

          {/* Favorites quick button */}
          <button
            onClick={() => handleNavigate('/favorites')}
            title="Избранное"
            className={`relative w-9 h-9 rounded-full bg-white border border-gray-200/80 flex items-center justify-center transition-colors cursor-pointer shadow-2xs ${
              activeTab === 'favorites' ? 'text-rose-600 border-rose-300' : 'text-gray-600 hover:text-rose-500'
            }`}
          >
            <Heart className="w-4 h-4" />
            {favorites.length > 0 && (
              <span className="absolute -top-1 -right-1 bg-rose-500 text-white text-[10px] font-bold w-4 h-4 rounded-full flex items-center justify-center shadow-xs">
                {favorites.length}
              </span>
            )}
          </button>

          {/* Theme button */}
          <button
            title="Переключить тему"
            className="w-9 h-9 rounded-full bg-white border border-gray-200/80 flex items-center justify-center text-gray-600 hover:text-black hover:border-gray-300 shadow-2xs transition-colors cursor-pointer"
          >
            <Sun className="w-4 h-4" />
          </button>

          {/* Notifications button with badge */}
          <button
            onClick={clearUnreadCount}
            title="Уведомления"
            className="relative w-9 h-9 rounded-full bg-white border border-gray-200/80 flex items-center justify-center text-gray-600 hover:text-black hover:border-gray-300 shadow-2xs transition-colors cursor-pointer"
          >
            <Bell className="w-4 h-4" />
            {unreadCount > 0 && (
              <span className="absolute -top-1 -right-1 bg-rose-500 text-white text-[10px] font-bold w-4 h-4 rounded-full flex items-center justify-center shadow-xs">
                {unreadCount}
              </span>
            )}
          </button>

          {/* User Profile / Auth */}
          {isAuthenticated && user ? (
            <div className="relative">
              <button
                onClick={() => setIsUserMenuOpen(!isUserMenuOpen)}
                className="flex items-center gap-2 pl-1 pr-2 py-1 rounded-full bg-white border border-gray-200/80 hover:border-gray-300 shadow-2xs transition-colors cursor-pointer"
              >
                <div className="w-7 h-7 rounded-full bg-gradient-to-tr from-indigo-500 to-purple-500 text-white flex items-center justify-center text-xs font-bold">
                  {user.firstName ? user.firstName[0].toUpperCase() : 'U'}
                </div>
                <span className="text-xs font-semibold text-gray-700 hidden sm:inline max-w-[90px] truncate">
                  {user.firstName || user.email}
                </span>
              </button>

              {/* User Dropdown */}
              {isUserMenuOpen && (
                <div
                  className="absolute right-0 mt-2 w-48 bg-white rounded-2xl shadow-xl border border-gray-100 py-1.5 z-50 animate-in fade-in zoom-in-95"
                  onMouseLeave={() => setIsUserMenuOpen(false)}
                >
                  <div className="px-3 py-2 border-b border-gray-100">
                    <p className="text-xs font-bold text-gray-900 truncate">
                      {user.firstName} {user.lastName}
                    </p>
                    <p className="text-[11px] text-gray-400 truncate">{user.email}</p>
                  </div>

                  {isAdmin && (
                    <button
                      onClick={() => {
                        setIsUserMenuOpen(false);
                        handleNavigate('/admin');
                      }}
                      className="w-full text-left px-3 py-2 text-xs font-bold text-purple-700 hover:bg-purple-50 flex items-center gap-2 cursor-pointer"
                    >
                      <Shield className="w-3.5 h-3.5 text-purple-600" />
                      Админ-панель
                    </button>
                  )}

                  <button
                    onClick={() => {
                      setIsUserMenuOpen(false);
                      handleNavigate('/profile');
                    }}
                    className="w-full text-left px-3 py-2 text-xs font-medium text-gray-700 hover:bg-gray-50 flex items-center gap-2 cursor-pointer"
                  >
                    <User className="w-3.5 h-3.5 text-gray-400" />
                    Мой профиль
                  </button>
                  <button
                    onClick={() => {
                      setIsUserMenuOpen(false);
                      handleNavigate('/orders');
                    }}
                    className="w-full text-left px-3 py-2 text-xs font-medium text-gray-700 hover:bg-gray-50 flex items-center gap-2 cursor-pointer"
                  >
                    <Package className="w-3.5 h-3.5 text-gray-400" />
                    Мои заказы
                  </button>
                  <button
                    onClick={() => {
                      setIsUserMenuOpen(false);
                      handleNavigate('/favorites');
                    }}
                    className="w-full text-left px-3 py-2 text-xs font-medium text-gray-700 hover:bg-gray-50 flex items-center gap-2 cursor-pointer"
                  >
                    <Heart className="w-3.5 h-3.5 text-rose-400" />
                    Избранное
                  </button>

                  <div className="border-t border-gray-100 my-1"></div>

                  <button
                    onClick={() => {
                      setIsUserMenuOpen(false);
                      logout();
                    }}
                    className="w-full text-left px-3 py-2 text-xs font-medium text-rose-600 hover:bg-rose-50 flex items-center gap-2 cursor-pointer"
                  >
                    <LogOut className="w-3.5 h-3.5 text-rose-500" />
                    Выйти
                  </button>
                </div>
              )}
            </div>
          ) : (
            <button
              onClick={() => openAuthModal('login')}
              className="px-4 py-1.5 rounded-full bg-black hover:bg-gray-800 text-white text-xs font-semibold shadow-xs transition-colors cursor-pointer"
            >
              Войти
            </button>
          )}
        </div>
      </div>

      {/* Mobile nav row */}
      <div className="flex md:hidden items-center justify-around mt-2 pt-2 border-t border-gray-200/50 overflow-x-auto gap-1">
        {navItems.map((item) => {
          const isActive = activeTab === item.id;
          return (
            <button
              key={item.id}
              onClick={() => handleNavigate(item.path)}
              className={`px-3 py-1 rounded-full text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1 ${
                isActive
                  ? 'bg-black text-white'
                  : 'text-gray-600 bg-white/50 hover:bg-gray-100'
              }`}
            >
              <span>{item.label}</span>
              {item.badge !== undefined && (
                <span className="bg-rose-500 text-white text-[9px] px-1 rounded-full">
                  {item.badge}
                </span>
              )}
            </button>
          );
        })}
      </div>
    </header>
  );
};
