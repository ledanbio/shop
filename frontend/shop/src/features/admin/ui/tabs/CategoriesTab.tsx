import React from 'react';
import { Plus, Edit2, Trash2, Tag, SlidersHorizontal } from 'lucide-react';
import type { CategoryResponse } from '../../../../shared/types';

interface CategoriesTabProps {
  categories: CategoryResponse[];
  isLoading: boolean;
  onCreate: () => void;
  onEdit: (cat: CategoryResponse) => void;
  onDelete: (id: number) => void;
}

export const CategoriesTab: React.FC<CategoriesTabProps> = ({
  categories,
  isLoading,
  onCreate,
  onEdit,
  onDelete,
}) => {
  return (
    <div className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex flex-col gap-4">
      <div className="flex items-center justify-between flex-wrap gap-3">
        <div>
          <h2 className="text-base font-bold text-gray-900">Категории каталога</h2>
          <p className="text-xs text-gray-500 mt-0.5">Управление категориями и структурой характеристик (Attribute Schema)</p>
        </div>
        <button
          onClick={onCreate}
          className="px-4 py-2 rounded-full bg-black text-white text-xs font-bold hover:bg-gray-800 transition-colors flex items-center gap-2 cursor-pointer shadow-xs"
        >
          <Plus className="w-4 h-4" />
          <span>Создать категорию</span>
        </button>
      </div>

      {isLoading ? (
        <div className="py-8 text-center text-gray-400 text-xs">Загрузка категорий...</div>
      ) : categories.length === 0 ? (
        <div className="py-8 text-center text-gray-400 text-xs">Категории не найдены</div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {categories.map((c) => {
            const fieldsObj = c.attributeSchema?.fields && typeof c.attributeSchema.fields === 'object'
              ? c.attributeSchema.fields
              : {};
            const attributeKeys = Object.keys(fieldsObj);

            return (
              <div
                key={c.id}
                className="p-4 bg-gray-50 rounded-2xl border border-gray-100 flex flex-col justify-between gap-3 transition-shadow hover:shadow-xs"
              >
                <div>
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-mono text-gray-400">ID #{c.id}</span>
                    {c.productCount !== undefined && (
                      <span className="text-[10px] bg-indigo-50 text-indigo-700 px-2 py-0.5 rounded font-bold">
                        {c.productCount} товаров
                      </span>
                    )}
                  </div>
                  <h3 className="text-sm font-bold text-gray-900 mt-1">{c.name}</h3>
                  <p className="text-xs text-gray-500 mt-0.5 line-clamp-2">
                    {c.description || 'Без описания'}
                  </p>

                  {/* Attributes preview */}
                  <div className="mt-3 pt-2.5 border-t border-gray-200/50 flex flex-col gap-1.5">
                    <div className="flex items-center gap-1.5 text-[11px] font-bold text-gray-600">
                      <SlidersHorizontal className="w-3 h-3 text-indigo-500" />
                      <span>Характеристики ({attributeKeys.length})</span>
                    </div>
                    {attributeKeys.length > 0 ? (
                      <div className="flex flex-wrap gap-1 max-h-16 overflow-hidden">
                        {attributeKeys.map((key) => {
                          const def = fieldsObj[key];
                          const label = def?.label || key;
                          const unit = def?.unit ? ` (${def.unit})` : '';
                          return (
                            <span
                              key={key}
                              className="text-[10px] bg-white border border-gray-200 text-gray-700 px-2 py-0.5 rounded-md flex items-center gap-1"
                              title={`${key} (${def?.type || 'string'})`}
                            >
                              <Tag className="w-2.5 h-2.5 text-gray-400" />
                              <span>{label}{unit}</span>
                            </span>
                          );
                        })}
                      </div>
                    ) : (
                      <span className="text-[11px] text-gray-400 italic">Схема характеристик не задана</span>
                    )}
                  </div>
                </div>

                <div className="flex items-center justify-end gap-1 pt-2 border-t border-gray-200/50">
                  <button
                    onClick={() => onEdit(c)}
                    className="p-1.5 text-gray-600 hover:text-black hover:bg-white rounded-lg transition-colors cursor-pointer"
                    title="Редактировать"
                  >
                    <Edit2 className="w-3.5 h-3.5" />
                  </button>
                  <button
                    onClick={() => onDelete(c.id)}
                    className="p-1.5 text-rose-500 hover:bg-white rounded-lg transition-colors cursor-pointer"
                    title="Удалить"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
