import React, { useCallback, useState } from 'react';
import { Package, Layers, ShoppingBag, Users, Shield } from 'lucide-react';
import { useNotification } from '../../../shared/context/NotificationContext';
import { useAdminProducts } from '../hooks/useAdminProducts';
import { useAdminCategories } from '../hooks/useAdminCategories';
import { useAdminOrders } from '../hooks/useAdminOrders';
import { useAdminUsers } from '../hooks/useAdminUsers';
import { ProductsTab } from './tabs/ProductsTab';
import { CategoriesTab } from './tabs/CategoriesTab';
import { OrdersTab } from './tabs/OrdersTab';
import { UsersTab } from './tabs/UsersTab';
import { ProductFormModal } from './modals/ProductFormModal';
import { CategoryFormModal } from './modals/CategoryFormModal';
import type { ProductResponse, CategoryResponse } from '../../../shared/types';

type AdminTab = 'products' | 'categories' | 'orders' | 'users';

export const AdminView: React.FC = () => {
  const { showNotification } = useNotification();
  const [activeTab, setActiveTab] = useState<AdminTab>('products');

  const handleError = useCallback((msg: string) => {
    showNotification(msg, 'error');
  }, [showNotification]);

  const productsHook = useAdminProducts(handleError);
  const categoriesHook = useAdminCategories(handleError);
  const ordersHook = useAdminOrders(handleError);
  const usersHook = useAdminUsers(handleError);

  const [isProductModalOpen, setIsProductModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<ProductResponse | null>(null);
  const [isCategoryModalOpen, setIsCategoryModalOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState<CategoryResponse | null>(null);

  const tabs = [
    { id: 'products' as AdminTab, label: 'Товары', icon: Package },
    { id: 'categories' as AdminTab, label: 'Категории', icon: Layers },
    { id: 'orders' as AdminTab, label: 'Заказы', icon: ShoppingBag },
    { id: 'users' as AdminTab, label: 'Пользователи', icon: Users },
  ];

  return (
    <div className="flex flex-col gap-6 animate-in fade-in duration-200">
      <div className="bg-gradient-to-r from-gray-900 via-slate-900 to-indigo-950 rounded-3xl p-6 md:p-8 text-white shadow-md flex items-center justify-between flex-wrap gap-4">
        <div className="flex items-center gap-4">
          <div className="w-12 h-12 rounded-2xl bg-white/10 border border-white/20 flex items-center justify-center text-white">
            <Shield className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl md:text-2xl font-black">Панель управления</h1>
            <p className="text-xs text-gray-300 mt-0.5">Управление каталогом, категориями, заказами и пользователями</p>
          </div>
        </div>
        <div className="flex items-center gap-2 flex-wrap text-xs">
          <div className="bg-white/10 px-3 py-1.5 rounded-2xl border border-white/10 flex items-center gap-2">
            <Package className="w-4 h-4 text-indigo-300" /><span>Товаров: {productsHook.total}</span>
          </div>
          <div className="bg-white/10 px-3 py-1.5 rounded-2xl border border-white/10 flex items-center gap-2">
            <Layers className="w-4 h-4 text-emerald-300" /><span>Категорий: {categoriesHook.categories.length}</span>
          </div>
          <div className="bg-white/10 px-3 py-1.5 rounded-2xl border border-white/10 flex items-center gap-2">
            <Users className="w-4 h-4 text-amber-300" /><span>Пользователей: {usersHook.users.length}</span>
          </div>
        </div>
      </div>

      <div className="flex items-center gap-2 border-b border-gray-200/80 pb-2 overflow-x-auto">
        {tabs.map((tab) => {
          const isActive = activeTab === tab.id;
          const Icon = tab.icon;
          return (
            <button
              key={tab.id}
              onClick={() => setActiveTab(tab.id)}
              className={`px-4 py-2 rounded-2xl text-xs font-bold transition-all flex items-center gap-2 cursor-pointer ${
                isActive ? 'bg-black text-white shadow-xs' : 'bg-white text-gray-700 border border-gray-200 hover:border-gray-400'
              }`}
            >
              <Icon className="w-4 h-4" /><span>{tab.label}</span>
            </button>
          );
        })}
      </div>

      {activeTab === 'products' && (
        <ProductsTab
          products={productsHook.products} total={productsHook.total} page={productsHook.page}
          totalPages={productsHook.totalPages} search={productsHook.search} isLoading={productsHook.isLoading}
          uploadingId={productsHook.uploadingId} onSearchChange={(s) => { productsHook.setSearch(s); productsHook.setPage(0); }}
          onPageChange={productsHook.setPage} onCreate={() => { setEditingProduct(null); setIsProductModalOpen(true); }}
          onEdit={(p) => { setEditingProduct(p); setIsProductModalOpen(true); }}
          onDelete={async (id) => { await productsHook.remove(id); showNotification('Товар удалён', 'info'); }}
          onRestore={async (id) => { await productsHook.restore(id); showNotification('Товар восстановлен', 'success'); }}
          onUploadImage={async (id, f) => { await productsHook.uploadImage(id, f); showNotification('Фото загружено', 'success'); }}
        />
      )}
      {activeTab === 'categories' && (
        <CategoriesTab
          categories={categoriesHook.categories} isLoading={categoriesHook.isLoading}
          onCreate={() => { setEditingCategory(null); setIsCategoryModalOpen(true); }}
          onEdit={(c) => { setEditingCategory(c); setIsCategoryModalOpen(true); }}
          onDelete={async (id) => { await categoriesHook.remove(id); showNotification('Категория удалена', 'info'); }}
        />
      )}
      {activeTab === 'orders' && (
        <OrdersTab
          orders={ordersHook.orders} page={ordersHook.page} totalPages={ordersHook.totalPages}
          isLoading={ordersHook.isLoading} onPageChange={ordersHook.setPage}
          onStatusChange={async (id, s) => { await ordersHook.updateStatus(id, s); showNotification('Статус обновлён', 'success'); }}
        />
      )}
      {activeTab === 'users' && (
        <UsersTab
          users={usersHook.users} isLoading={usersHook.isLoading}
          onPromote={async (id) => { await usersHook.promote(id); showNotification('Роль ADMIN выдана', 'success'); }}
          onDemote={async (id) => { await usersHook.demote(id); showNotification('Роль снята', 'info'); }}
          onDelete={async (id) => { await usersHook.remove(id); showNotification('Пользователь удалён', 'info'); }}
        />
      )}

      <ProductFormModal
        isOpen={isProductModalOpen} onClose={() => setIsProductModalOpen(false)}
        product={editingProduct} categories={categoriesHook.categories}
        onSave={async (id, body) => {
          await productsHook.save(id, body);
          showNotification(id ? 'Товар обновлён!' : 'Товар создан!', 'success');
        }}
      />
      <CategoryFormModal
        isOpen={isCategoryModalOpen} onClose={() => setIsCategoryModalOpen(false)}
        category={editingCategory}
        onSave={async (id, body) => {
          await categoriesHook.save(id, body);
          showNotification(id ? 'Категория обновлена!' : 'Категория создана!', 'success');
        }}
      />
    </div>
  );
};
