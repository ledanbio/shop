import React from 'react';
import { Edit2, Trash2, RotateCcw, Upload, Search, ChevronLeft, ChevronRight, Loader2, Plus } from 'lucide-react';
import type { ProductResponse } from '../../../../shared/types';

interface ProductsTabProps {
  products: ProductResponse[];
  total: number;
  page: number;
  totalPages: number;
  search: string;
  isLoading: boolean;
  uploadingId: number | null;
  onSearchChange: (val: string) => void;
  onPageChange: (val: number) => void;
  onCreate: () => void;
  onEdit: (product: ProductResponse) => void;
  onDelete: (id: number) => void;
  onRestore: (id: number) => void;
  onUploadImage: (id: number, file: File) => void;
}

export const ProductsTab: React.FC<ProductsTabProps> = ({
  products, page, totalPages, search, isLoading, uploadingId,
  onSearchChange, onPageChange, onCreate, onEdit, onDelete, onRestore, onUploadImage,
}) => {
  return (
    <div className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex flex-col gap-4">
      <div className="flex items-center justify-between flex-wrap gap-3">
        <div className="flex items-center bg-gray-50 border border-gray-200 rounded-2xl px-3 py-2 w-full sm:w-72">
          <Search className="w-4 h-4 text-gray-400 mr-2 shrink-0" />
          <input
            type="text"
            placeholder="Поиск товаров..."
            value={search}
            onChange={(e) => onSearchChange(e.target.value)}
            className="w-full text-xs bg-transparent focus:outline-none"
          />
        </div>
        <button
          onClick={onCreate}
          className="px-4 py-2 rounded-full bg-black text-white text-xs font-bold hover:bg-gray-800 transition-colors flex items-center gap-2 cursor-pointer shadow-xs"
        >
          <Plus className="w-4 h-4" />
          <span>Создать товар</span>
        </button>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-left text-xs border-collapse">
          <thead>
            <tr className="border-b border-gray-100 text-gray-400 uppercase tracking-wider font-bold">
              <th className="py-3 px-3">Фото</th>
              <th className="py-3 px-3">Название</th>
              <th className="py-3 px-3">SKU</th>
              <th className="py-3 px-3">Категория</th>
              <th className="py-3 px-3">Цена</th>
              <th className="py-3 px-3">Остаток</th>
              <th className="py-3 px-3">Статус</th>
              <th className="py-3 px-3 text-right">Действия</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {isLoading ? (
              <tr><td colSpan={8} className="py-8 text-center text-gray-400">Загрузка товаров...</td></tr>
            ) : products.length === 0 ? (
              <tr><td colSpan={8} className="py-8 text-center text-gray-400">Товары не найдены</td></tr>
            ) : (
              products.map((p) => (
                <tr key={p.id} className="hover:bg-gray-50/70 transition-colors">
                  <td className="py-3 px-3">
                    <div className="relative group w-10 h-10 rounded-xl bg-gray-50 border border-gray-200 overflow-hidden flex items-center justify-center">
                      {p.imageUrl ? (
                        <img src={p.imageUrl} alt={p.name} className="w-full h-full object-cover" />
                      ) : (
                        <span className="text-[10px] font-bold text-gray-500">{p.name.slice(0, 2).toUpperCase()}</span>
                      )}
                      <label className="absolute inset-0 bg-black/60 text-white flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity cursor-pointer">
                        {uploadingId === p.id ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Upload className="w-3.5 h-3.5" />}
                        <input
                          type="file" accept="image/*" disabled={uploadingId === p.id} className="hidden"
                          onChange={(e) => { const f = e.target.files?.[0]; if (f) onUploadImage(p.id, f); }}
                        />
                      </label>
                    </div>
                  </td>
                  <td className="py-3 px-3 font-bold text-gray-900 max-w-[200px] truncate">{p.name}</td>
                  <td className="py-3 px-3 font-mono text-gray-500">{p.sku || '—'}</td>
                  <td className="py-3 px-3 text-gray-600"><span className="bg-gray-100 px-2 py-0.5 rounded text-[11px]">{p.categoryName || '—'}</span></td>
                  <td className="py-3 px-3 font-bold text-gray-900">{Number(p.price).toLocaleString('ru-RU')} ₽</td>
                  <td className="py-3 px-3"><span className={p.stockQuantity > 0 ? 'text-emerald-600 font-semibold' : 'text-rose-500 font-semibold'}>{p.stockQuantity} шт.</span></td>
                  <td className="py-3 px-3">
                    <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${p.isActive === false ? 'bg-rose-50 text-rose-600 border-rose-200' : 'bg-emerald-50 text-emerald-700 border-emerald-200'}`}>
                      {p.isActive === false ? 'Удалён' : 'Активен'}
                    </span>
                  </td>
                  <td className="py-3 px-3 text-right">
                    <div className="flex items-center justify-end gap-1">
                      <button onClick={() => onEdit(p)} className="p-1.5 text-gray-500 hover:text-indigo-600 rounded-lg"><Edit2 className="w-3.5 h-3.5" /></button>
                      {p.isActive === false ? (
                        <button onClick={() => onRestore(p.id)} className="p-1.5 text-emerald-600 hover:bg-emerald-50 rounded-lg" title="Восстановить"><RotateCcw className="w-3.5 h-3.5" /></button>
                      ) : (
                        <button onClick={() => onDelete(p.id)} className="p-1.5 text-rose-500 hover:bg-rose-50 rounded-lg" title="Удалить"><Trash2 className="w-3.5 h-3.5" /></button>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {totalPages > 1 && (
        <div className="flex items-center justify-between border-t border-gray-100 pt-3 text-xs">
          <span className="text-gray-400">Страница {page + 1} из {totalPages}</span>
          <div className="flex items-center gap-1">
            <button disabled={page === 0} onClick={() => onPageChange(page - 1)} className="p-1.5 rounded-lg border disabled:opacity-40"><ChevronLeft className="w-3.5 h-3.5" /></button>
            <button disabled={page >= totalPages - 1} onClick={() => onPageChange(page + 1)} className="p-1.5 rounded-lg border disabled:opacity-40"><ChevronRight className="w-3.5 h-3.5" /></button>
          </div>
        </div>
      )}
    </div>
  );
};
