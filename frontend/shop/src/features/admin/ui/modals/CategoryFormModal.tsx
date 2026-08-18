import React, { useState, useEffect } from 'react';
import { Plus, Trash2, Settings, Code, Sparkles } from 'lucide-react';
import { Modal } from '../../../../shared/ui/Modal';
import type { CategoryRequest, CategoryResponse } from '../../../../shared/types';

interface CategoryFormModalProps {
  isOpen: boolean;
  onClose: () => void;
  category: CategoryResponse | null;
  onSave: (id: number | null, body: CategoryRequest) => Promise<void>;
}

export type AttributeType = 'string' | 'integer' | 'number' | 'boolean' | 'enum';

export interface AttributeFieldDefinition {
  key: string;
  label: string;
  type: AttributeType;
  unit?: string;
  required?: boolean;
  min?: number | '';
  max?: number | '';
  allowedValuesInput?: string; // Comma-separated for editing
}

export const CategoryFormModal: React.FC<CategoryFormModalProps> = ({
  isOpen,
  onClose,
  category,
  onSave,
}) => {
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [fields, setFields] = useState<AttributeFieldDefinition[]>([]);
  const [isJsonMode, setIsJsonMode] = useState(false);
  const [rawJson, setRawJson] = useState('{\n  "fields": {}\n}');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    if (category) {
      setName(category.name);
      setDescription(category.description || '');

      const schema = category.attributeSchema || {};
      const fieldsObj = (schema.fields && typeof schema.fields === 'object') ? schema.fields : {};
      const parsedFields: AttributeFieldDefinition[] = Object.entries(fieldsObj).map(([k, def]: [string, any]) => {
        const allowedArr = Array.isArray(def?.allowed_values) ? def.allowed_values : [];
        return {
          key: k,
          label: def?.label || k,
          type: (def?.type as AttributeType) || 'string',
          unit: def?.unit || '',
          required: !!def?.required,
          min: def?.min !== undefined && def?.min !== null ? def.min : '',
          max: def?.max !== undefined && def?.max !== null ? def.max : '',
          allowedValuesInput: allowedArr.join(', '),
        };
      });

      setFields(parsedFields);
      setRawJson(JSON.stringify(schema, null, 2));
    } else {
      setName('');
      setDescription('');
      setFields([]);
      setRawJson('{\n  "fields": {}\n}');
    }
    setIsJsonMode(false);
    setErrorMsg(null);
  }, [category, isOpen]);

  const addField = () => {
    const nextIndex = fields.length + 1;
    setFields([
      ...fields,
      {
        key: `attribute_${nextIndex}`,
        label: `Характеристика ${nextIndex}`,
        type: 'string',
        unit: '',
        required: false,
        min: '',
        max: '',
        allowedValuesInput: '',
      },
    ]);
  };

  const removeField = (index: number) => {
    setFields(fields.filter((_, i) => i !== index));
  };

  const updateField = (index: number, patch: Partial<AttributeFieldDefinition>) => {
    setFields(fields.map((f, i) => (i === index ? { ...f, ...patch } : f)));
  };

  const syncFieldsToJson = () => {
    const fieldsObj: Record<string, any> = {};
    for (const f of fields) {
      const trimmedKey = f.key.trim();
      if (!trimmedKey) continue;
      const def: Record<string, any> = {
        type: f.type,
        label: f.label.trim() || trimmedKey,
      };
      if (f.unit?.trim()) def.unit = f.unit.trim();
      if (f.required) def.required = true;

      if ((f.type === 'integer' || f.type === 'number')) {
        if (f.min !== '' && f.min !== undefined) def.min = Number(f.min);
        if (f.max !== '' && f.max !== undefined) def.max = Number(f.max);
      }

      if (f.type === 'enum' && f.allowedValuesInput) {
        const vals = f.allowedValuesInput
          .split(',')
          .map((v) => v.trim())
          .filter(Boolean);
        if (vals.length > 0) {
          def.allowed_values = vals;
        }
      }
      fieldsObj[trimmedKey] = def;
    }
    const schema = { fields: fieldsObj };
    setRawJson(JSON.stringify(schema, null, 2));
    return schema;
  };

  const toggleJsonMode = () => {
    if (!isJsonMode) {
      syncFieldsToJson();
      setIsJsonMode(true);
    } else {
      try {
        const parsed = JSON.parse(rawJson);
        const fieldsObj = (parsed.fields && typeof parsed.fields === 'object') ? parsed.fields : {};
        const parsedFields: AttributeFieldDefinition[] = Object.entries(fieldsObj).map(([k, def]: [string, any]) => {
          const allowedArr = Array.isArray(def?.allowed_values) ? def.allowed_values : [];
          return {
            key: k,
            label: def?.label || k,
            type: (def?.type as AttributeType) || 'string',
            unit: def?.unit || '',
            required: !!def?.required,
            min: def?.min !== undefined && def?.min !== null ? def.min : '',
            max: def?.max !== undefined && def?.max !== null ? def.max : '',
            allowedValuesInput: allowedArr.join(', '),
          };
        });
        setFields(parsedFields);
        setIsJsonMode(false);
        setErrorMsg(null);
      } catch (e: any) {
        setErrorMsg('Ошибка в синтаксисе JSON: ' + e.message);
      }
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!name.trim()) {
      setErrorMsg('Укажите название категории');
      return;
    }

    let finalSchema: Record<string, any> = { fields: {} };

    if (isJsonMode) {
      try {
        finalSchema = JSON.parse(rawJson);
      } catch (err: any) {
        setErrorMsg('Некорректный JSON схемы: ' + err.message);
        return;
      }
    } else {
      finalSchema = syncFieldsToJson();
    }

    setIsSubmitting(true);
    try {
      await onSave(category ? category.id : null, {
        name: name.trim(),
        description: description.trim() || undefined,
        attributeSchema: finalSchema,
      });
      onClose();
    } catch (err: any) {
      setErrorMsg(err.message || 'Ошибка сохранения категории');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={category ? 'Редактировать категорию' : 'Новая категория'}
      maxWidth="max-w-2xl"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-4 max-h-[80vh] overflow-y-auto pr-1">
        {errorMsg && (
          <div className="p-3 rounded-2xl bg-rose-50 border border-rose-200 text-rose-700 text-xs font-medium">
            {errorMsg}
          </div>
        )}

        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          <div>
            <label className="block text-xs font-bold text-gray-700 mb-1">Название категории *</label>
            <input
              type="text"
              required
              placeholder="Например: Игровые мыши, Ноутбуки"
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
            />
          </div>

          <div>
            <label className="block text-xs font-bold text-gray-700 mb-1">Описание</label>
            <input
              type="text"
              placeholder="Краткое описание категории"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              className="w-full text-xs px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl focus:outline-none focus:border-black focus:bg-white"
            />
          </div>
        </div>

        {/* Attribute schema section */}
        <div className="border border-gray-200 rounded-2xl p-4 bg-gray-50/60 flex flex-col gap-3">
          <div className="flex items-center justify-between flex-wrap gap-2">
            <div className="flex items-center gap-2">
              <Settings className="w-4 h-4 text-gray-700" />
              <span className="text-xs font-bold text-gray-900">Характеристики товаров категории (Attribute Schema)</span>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={toggleJsonMode}
                className="px-2.5 py-1 text-[11px] font-bold rounded-xl border border-gray-300 bg-white hover:bg-gray-100 flex items-center gap-1.5 cursor-pointer text-gray-700 transition-colors"
              >
                {isJsonMode ? <Sparkles className="w-3 h-3 text-indigo-600" /> : <Code className="w-3 h-3 text-gray-500" />}
                <span>{isJsonMode ? 'Визуальный конструктор' : 'JSON режим'}</span>
              </button>
              {!isJsonMode && (
                <button
                  type="button"
                  onClick={addField}
                  className="px-3 py-1 bg-black text-white text-[11px] font-bold rounded-xl hover:bg-gray-800 flex items-center gap-1 cursor-pointer transition-colors shadow-2xs"
                >
                  <Plus className="w-3 h-3" />
                  <span>Добавить характеристику</span>
                </button>
              )}
            </div>
          </div>

          <p className="text-[11px] text-gray-500 leading-relaxed">
            Задайте характеристики для товаров этой категории (например, DPI, подключение, диагональ экрана). Они будут валидироваться бэкендом и отображаться в фильтрах каталога.
          </p>

          {isJsonMode ? (
            <div>
              <textarea
                rows={9}
                value={rawJson}
                onChange={(e) => setRawJson(e.target.value)}
                className="w-full text-xs font-mono p-3 bg-white border border-gray-200 rounded-2xl focus:outline-none focus:border-black resize-y"
              />
            </div>
          ) : (
            <div className="flex flex-col gap-3">
              {fields.length === 0 ? (
                <div className="py-6 text-center border-2 border-dashed border-gray-200 rounded-2xl bg-white/50 text-gray-400 text-xs flex flex-col items-center gap-2">
                  <span>Характеристики для категории пока не добавлены</span>
                  <button
                    type="button"
                    onClick={addField}
                    className="text-xs text-indigo-600 font-bold hover:underline cursor-pointer"
                  >
                    + Добавить первую характеристику
                  </button>
                </div>
              ) : (
                fields.map((f, idx) => (
                  <div
                    key={idx}
                    className="p-3.5 bg-white border border-gray-200 rounded-2xl shadow-2xs flex flex-col gap-2.5 transition-all"
                  >
                    <div className="grid grid-cols-1 sm:grid-cols-12 gap-2 items-center">
                      {/* Field Key */}
                      <div className="sm:col-span-3">
                        <label className="block text-[10px] font-bold text-gray-500 uppercase tracking-wider mb-0.5">Ключ (код)</label>
                        <input
                          type="text"
                          required
                          placeholder="dpi, battery_hours"
                          value={f.key}
                          onChange={(e) => updateField(idx, { key: e.target.value.replace(/\s+/g, '_').toLowerCase() })}
                          className="w-full text-xs font-mono px-2.5 py-1.5 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black"
                        />
                      </div>

                      {/* Field Label */}
                      <div className="sm:col-span-4">
                        <label className="block text-[10px] font-bold text-gray-500 uppercase tracking-wider mb-0.5">Название (Label)</label>
                        <input
                          type="text"
                          placeholder="Разрешение сенсора"
                          value={f.label}
                          onChange={(e) => updateField(idx, { label: e.target.value })}
                          className="w-full text-xs px-2.5 py-1.5 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black"
                        />
                      </div>

                      {/* Field Type */}
                      <div className="sm:col-span-3">
                        <label className="block text-[10px] font-bold text-gray-500 uppercase tracking-wider mb-0.5">Тип</label>
                        <select
                          value={f.type}
                          onChange={(e) => updateField(idx, { type: e.target.value as AttributeType })}
                          className="w-full text-xs px-2.5 py-1.5 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black"
                        >
                          <option value="string">Текст (string)</option>
                          <option value="integer">Целое число (integer)</option>
                          <option value="number">Число с точкой (number)</option>
                          <option value="boolean">Логический (boolean)</option>
                          <option value="enum">Список значений (enum)</option>
                        </select>
                      </div>

                      {/* Unit */}
                      <div className="sm:col-span-1">
                        <label className="block text-[10px] font-bold text-gray-500 uppercase tracking-wider mb-0.5">Ед. изм.</label>
                        <input
                          type="text"
                          placeholder="DPI, г"
                          value={f.unit || ''}
                          onChange={(e) => updateField(idx, { unit: e.target.value })}
                          className="w-full text-xs px-2 py-1.5 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black"
                        />
                      </div>

                      {/* Delete */}
                      <div className="sm:col-span-1 flex justify-end pt-3 sm:pt-0">
                        <button
                          type="button"
                          onClick={() => removeField(idx)}
                          className="p-1.5 text-gray-400 hover:text-rose-600 hover:bg-rose-50 rounded-xl transition-colors cursor-pointer"
                          title="Удалить характеристику"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>

                    {/* Secondary row for field type options (min/max or enum values or required) */}
                    <div className="flex items-center flex-wrap gap-4 pt-1 border-t border-gray-100 text-xs">
                      <label className="flex items-center gap-1.5 font-bold text-gray-700 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={f.required}
                          onChange={(e) => updateField(idx, { required: e.target.checked })}
                          className="rounded border-gray-300 text-black focus:ring-black"
                        />
                        <span>Обязательное поле для товара</span>
                      </label>

                      {(f.type === 'integer' || f.type === 'number') && (
                        <div className="flex items-center gap-2 ml-auto">
                          <span className="text-[11px] text-gray-500 font-medium">Диапазон:</span>
                          <input
                            type="number"
                            placeholder="Мин"
                            value={f.min}
                            onChange={(e) => updateField(idx, { min: e.target.value === '' ? '' : Number(e.target.value) })}
                            className="w-20 text-xs px-2 py-1 bg-gray-50 border border-gray-200 rounded-lg"
                          />
                          <span className="text-gray-400">—</span>
                          <input
                            type="number"
                            placeholder="Макс"
                            value={f.max}
                            onChange={(e) => updateField(idx, { max: e.target.value === '' ? '' : Number(e.target.value) })}
                            className="w-20 text-xs px-2 py-1 bg-gray-50 border border-gray-200 rounded-lg"
                          />
                        </div>
                      )}

                      {f.type === 'enum' && (
                        <div className="flex items-center gap-2 flex-1 min-w-[200px]">
                          <span className="text-[11px] text-gray-500 font-medium whitespace-nowrap">Варианты (через запятую):</span>
                          <input
                            type="text"
                            placeholder="WIRED, WIRELESS, BLUETOOTH"
                            value={f.allowedValuesInput || ''}
                            onChange={(e) => updateField(idx, { allowedValuesInput: e.target.value })}
                            className="flex-1 text-xs px-2.5 py-1 bg-gray-50 border border-gray-200 rounded-lg font-mono"
                          />
                        </div>
                      )}
                    </div>
                  </div>
                ))
              )}
            </div>
          )}
        </div>

        <button
          type="submit"
          disabled={isSubmitting}
          className="mt-2 w-full py-3 rounded-full bg-black text-white text-xs font-bold hover:bg-gray-800 transition-colors disabled:opacity-50 cursor-pointer shadow-xs"
        >
          {isSubmitting ? 'Сохранение...' : 'Сохранить категорию'}
        </button>
      </form>
    </Modal>
  );
};
