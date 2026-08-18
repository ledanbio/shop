import React, { useState, useEffect } from 'react';
import { Mail, Plus, Trash2, Edit2, Save } from 'lucide-react';
import { api } from '../../shared/api/client';
import { useAuth } from '../../shared/context/AuthContext';
import { useNotification } from '../../shared/context/NotificationContext';
import { Modal } from '../../shared/ui/Modal';
import type { SavedAddressResponse, SavedAddressRequest } from '../../shared/types';
import { User as UserIcon } from 'lucide-react';

export const ProfileView: React.FC = () => {
  const { user, profile, refreshProfile, logout, isAuthenticated, openAuthModal } = useAuth();
  const { showNotification } = useNotification();

  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [phone, setPhone] = useState('');
  const [isUpdatingProfile, setIsUpdatingProfile] = useState(false);

  // Addresses
  const [addresses, setAddresses] = useState<SavedAddressResponse[]>([]);
  const [isAddressModalOpen, setIsAddressModalOpen] = useState(false);
  const [editingAddressId, setEditingAddressId] = useState<number | null>(null);
  const [addressName, setAddressName] = useState('');
  const [addressValue, setAddressValue] = useState('');
  const [addressPhone, setAddressPhone] = useState('');
  const [addressDefault, setAddressDefault] = useState(false);
  const [isSavingAddress, setIsSavingAddress] = useState(false);

  useEffect(() => {
    if (profile) {
      setFirstName(profile.firstName || '');
      setLastName(profile.lastName || '');
      setPhone(profile.phone || '');
    }
  }, [profile]);

  const loadAddresses = async () => {
    if (!isAuthenticated) return;
    try {
      const list = await api.profile.getAddresses();
      setAddresses(list || []);
    } catch {
      setAddresses([]);
    }
  };

  useEffect(() => {
    loadAddresses();
  }, [isAuthenticated]);

  const handleUpdateProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsUpdatingProfile(true);
    try {
      await api.profile.update({ firstName, lastName, phone: phone || undefined });
      await refreshProfile();
      showNotification('Профиль успешно обновлен!', 'success');
    } catch (err: any) {
      showNotification(err.message || 'Ошибка обновления профиля', 'error');
    } finally {
      setIsUpdatingProfile(false);
    }
  };

  const handleOpenNewAddress = () => {
    setEditingAddressId(null);
    setAddressName('');
    setAddressValue('');
    setAddressPhone(phone || '');
    setAddressDefault(false);
    setIsAddressModalOpen(true);
  };

  const handleOpenEditAddress = (addr: SavedAddressResponse) => {
    setEditingAddressId(addr.id);
    setAddressName(addr.name);
    setAddressValue(addr.address);
    setAddressPhone(addr.phone || '');
    setAddressDefault(addr.defaultAddress);
    setIsAddressModalOpen(true);
  };

  const handleDeleteAddress = async (id: number) => {
    try {
      await api.profile.deleteAddress(id);
      showNotification('Адрес удален', 'info');
      await loadAddresses();
    } catch (err: any) {
      showNotification(err.message || 'Ошибка удаления адреса', 'error');
    }
  };

  const handleSaveAddress = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsSavingAddress(true);
    const req: SavedAddressRequest = {
      name: addressName,
      address: addressValue,
      phone: addressPhone || undefined,
      defaultAddress: addressDefault,
    };

    try {
      if (editingAddressId) {
        await api.profile.updateAddress(editingAddressId, req);
        showNotification('Адрес обновлен!', 'success');
      } else {
        await api.profile.addAddress(req);
        showNotification('Адрес добавлен!', 'success');
      }
      setIsAddressModalOpen(false);
      await loadAddresses();
    } catch (err: any) {
      showNotification(err.message || 'Ошибка сохранения адреса', 'error');
    } finally {
      setIsSavingAddress(false);
    }
  };

  if (!isAuthenticated) {
    return (
      <div className="bg-white rounded-3xl border border-gray-200/80 p-12 text-center max-w-xl mx-auto flex flex-col items-center">
        <div className="w-20 h-20 rounded-3xl bg-gray-50 border border-gray-100 flex items-center justify-center text-gray-400 mb-4">
          <UserIcon className="w-10 h-10" />
        </div>
        <h2 className="text-xl font-bold text-gray-900">Личный кабинет</h2>
        <p className="text-xs text-gray-500 mt-2 max-w-xs leading-relaxed">
          Войдите, чтобы редактировать личные данные и управлять адресами доставки.
        </p>
        <button
          onClick={() => openAuthModal('login')}
          className="mt-6 px-6 py-3 rounded-full bg-black text-white text-xs font-bold hover:bg-gray-800 transition-colors cursor-pointer shadow-xs"
        >
          Войти в аккаунт
        </button>
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto flex flex-col gap-8">
      {/* Profile Header Card */}
      <div className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex items-center justify-between flex-wrap gap-4">
        <div className="flex items-center gap-4">
          <div className="w-16 h-16 rounded-3xl bg-gradient-to-tr from-indigo-500 to-purple-600 text-white font-bold text-2xl flex items-center justify-center shadow-xs">
            {firstName ? firstName[0].toUpperCase() : 'U'}
          </div>
          <div>
            <h2 className="text-lg font-bold text-gray-900">
              {firstName} {lastName}
            </h2>
            <div className="flex items-center gap-2 text-xs text-gray-400 mt-0.5">
              <Mail className="w-3.5 h-3.5" />
              <span>{user?.email}</span>
            </div>
          </div>
        </div>

        <button
          onClick={logout}
          className="px-4 py-2 rounded-full border border-rose-200 text-rose-600 hover:bg-rose-50 text-xs font-semibold transition-colors cursor-pointer"
        >
          Выйти из аккаунта
        </button>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Personal Details Form */}
        <div className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex flex-col gap-4">
          <h3 className="text-base font-bold text-gray-900 pb-2 border-b border-gray-100">
            Личные данные
          </h3>

          <form onSubmit={handleUpdateProfile} className="flex flex-col gap-3.5">
            <div>
              <label className="block text-xs font-semibold text-gray-700 mb-1">Имя</label>
              <input
                type="text"
                required
                value={firstName}
                onChange={(e) => setFirstName(e.target.value)}
                className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-gray-700 mb-1">Фамилия</label>
              <input
                type="text"
                required
                value={lastName}
                onChange={(e) => setLastName(e.target.value)}
                className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-gray-700 mb-1">Телефон</label>
              <input
                type="tel"
                placeholder="+7 (999) 000-00-00"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
              />
            </div>

            <button
              type="submit"
              disabled={isUpdatingProfile}
              className="mt-2 py-3 rounded-full bg-black hover:bg-gray-800 text-white text-xs font-bold transition-all disabled:opacity-50 cursor-pointer shadow-xs flex items-center justify-center gap-2"
            >
              <Save className="w-4 h-4" />
              <span>{isUpdatingProfile ? 'Сохранение...' : 'Сохранить изменения'}</span>
            </button>
          </form>
        </div>

        {/* Saved Addresses */}
        <div className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between pb-2 border-b border-gray-100 mb-3">
              <h3 className="text-base font-bold text-gray-900">Адреса доставки</h3>
              <button
                onClick={handleOpenNewAddress}
                className="text-xs font-bold text-indigo-600 hover:text-indigo-800 flex items-center gap-1 cursor-pointer"
              >
                <Plus className="w-3.5 h-3.5" />
                <span>Добавить</span>
              </button>
            </div>

            {addresses.length === 0 ? (
              <div className="text-center py-8 text-gray-400 text-xs">
                У вас нет сохранённых адресов. Добавьте адрес для быстрого оформления заказов.
              </div>
            ) : (
              <div className="space-y-3 max-h-64 overflow-y-auto pr-1">
                {addresses.map((addr) => (
                  <div
                    key={addr.id}
                    className="p-3.5 bg-gray-50 rounded-2xl border border-gray-100 flex items-start justify-between gap-2"
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-bold text-gray-900">{addr.name}</span>
                        {addr.defaultAddress && (
                          <span className="text-[10px] bg-indigo-100 text-indigo-700 px-1.5 py-0.2 rounded font-semibold">
                            Основной
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-gray-600 mt-1">{addr.address}</p>
                      {addr.phone && (
                        <p className="text-[11px] text-gray-400 mt-0.5">{addr.phone}</p>
                      )}
                    </div>

                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        onClick={() => handleOpenEditAddress(addr)}
                        className="p-1.5 text-gray-400 hover:text-gray-900 cursor-pointer"
                      >
                        <Edit2 className="w-3.5 h-3.5" />
                      </button>
                      <button
                        onClick={() => handleDeleteAddress(addr.id)}
                        className="p-1.5 text-gray-400 hover:text-rose-600 cursor-pointer"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Address Modal */}
      <Modal
        isOpen={isAddressModalOpen}
        onClose={() => setIsAddressModalOpen(false)}
        title={editingAddressId ? 'Редактировать адрес' : 'Новый адрес доставки'}
        maxWidth="max-w-md"
      >
        <form onSubmit={handleSaveAddress} className="flex flex-col gap-3.5">
          <div>
            <label className="block text-xs font-semibold text-gray-700 mb-1">
              Название (например: Дом, Работа)
            </label>
            <input
              type="text"
              required
              placeholder="Дом"
              value={addressName}
              onChange={(e) => setAddressName(e.target.value)}
              className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-gray-700 mb-1">Полный адрес</label>
            <textarea
              required
              rows={2}
              placeholder="г. Москва, ул. Ленина, д. 10, кв. 5"
              value={addressValue}
              onChange={(e) => setAddressValue(e.target.value)}
              className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white resize-none"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-gray-700 mb-1">Телефон</label>
            <input
              type="tel"
              placeholder="+7 (999) 000-00-00"
              value={addressPhone}
              onChange={(e) => setAddressPhone(e.target.value)}
              className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
            />
          </div>

          <label className="flex items-center gap-2 text-xs text-gray-700 cursor-pointer pt-1">
            <input
              type="checkbox"
              checked={addressDefault}
              onChange={(e) => setAddressDefault(e.target.checked)}
              className="rounded border-gray-300 text-black focus:ring-black"
            />
            <span>Использовать как основной адрес доставки</span>
          </label>

          <button
            type="submit"
            disabled={isSavingAddress}
            className="mt-2 py-3 rounded-full bg-black hover:bg-gray-800 text-white text-xs font-bold transition-all disabled:opacity-50 cursor-pointer shadow-xs"
          >
            {isSavingAddress ? 'Сохранение...' : 'Сохранить адрес'}
          </button>
        </form>
      </Modal>
    </div>
  );
};
