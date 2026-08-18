import React, { useState, useEffect, useMemo } from 'react';
import { Sparkles, Code, Info, Layers, Tag } from 'lucide-react';
import { Modal } from '../../../../shared/ui/Modal';
import type { ProductRequest, ProductResponse, CategoryResponse } from '../../../../shared/types';

interface ProductFormModalProps {
  isOpen: boolean;
  onClose: () => void;
  product: ProductResponse | null;
  categories: CategoryResponse[];
  onSave: (id: number | null, body: ProductRequest) => Promise<void>;
}

function transliterate(text: string): string {
  const map: Record<string, string> = {
    а: 'a', б: 'b', в: 'v', г: 'g', д: 'd', е: 'e', ё: 'yo', ж: 'zh',
    з: 'z', и: 'i', й: 'y', к: 'k', л: 'l', м: 'm', н: 'n', о: 'o',
    п: 'p', р: 'r', с: 's', т: 't', у: 'u', ф: 'f', х: 'kh', ц: 'ts',
    ч: 'ch', ш: 'sh', щ: 'shch', ъ: '', ы: 'y', ь: '', э: 'e', ю: 'yu', я: 'ya',
  };
  return text
    .toLowerCase()
    .split('')
    .map((ch) => (map[ch] !== undefined ? map[ch] : ch))
    .join('')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '');
}

export const ProductFormModal: React.FC<ProductFormModalProps> = ({
  isOpen,
  onClose,
  product,
  categories,
  onSave,
}) => {
  const [form, setForm] = useState({
    name: '',
    sku: '',
    slug: '',
    brand: '',
    model: '',
    barcode: '',
    description: '',
    price: '' as number | '',
    oldPrice: '' as number | '',
    stockQuantity: 10 as number | '',
    lowStockThreshold: '' as number | '',
    weightGrams: '' as number | '',
    warrantyMonths: 12 as number | '',
    countryOfOrigin: 'Россия',
    categoryId: 1 as number | '',
    isActive: true,
    isOnSale: false,
    isFeatured: false,
  });

  const [dynamicAttrs, setDynamicAttrs] = useState<Record<string, any>>({});
  const [isRawJsonMode, setIsRawJsonMode] = useState(false);
  const [rawJson, setRawJson] = useState('{}');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Find currently selected category
  const selectedCategory = useMemo(() => {
    if (!form.categoryId) return null;
    return categories.find((c) => c.id === Number(form.categoryId)) || null;
  }, [categories, form.categoryId]);

  // Schema fields of selected category
  const categoryFields = useMemo(() => {
    const schema = selectedCategory?.attributeSchema;
    if (schema && typeof schema === 'object' && schema.fields && typeof schema.fields === 'object') {
      return schema.fields as Record<string, any>;
    }
    return {} as Record<string, any>;
  }, [selectedCategory]);

  useEffect(() => {
    if (product) {
      const cat = categories.find((c) => c.name === product.categoryName);
      const initialCategoryId = cat ? cat.id : categories[0]?.id || 1;

      setForm({
        name: product.name || '',
        sku: product.sku || '',
        slug: product.slug || '',
        brand: product.brand || '',
        model: product.model || '',
        barcode: product.barcode || '',
        description: product.description || '',
        price: product.price ?? '',
        oldPrice: product.oldPrice ?? '',
        stockQuantity: product.stockQuantity ?? 0,
        lowStockThreshold: product.lowStockThreshold ?? '',
        weightGrams: product.weightGrams ?? '',
        warrantyMonths: product.warrantyMonths ?? '',
        countryOfOrigin: product.countryOfOrigin || '',
        categoryId: initialCategoryId,
        isActive: product.isActive !== false,
        isOnSale: !!product.isOnSale,
        isFeatured: !!product.isFeatured,
      });

      const attrs = product.attributes || {};
      setDynamicAttrs(attrs);
      setRawJson(JSON.stringify(attrs, null, 2));
    } else {
      const stamp = Date.now().toString().slice(-6);
      const defaultCatId = categories[0]?.id || 1;

      setForm({
        name: '',
        sku: `SKU-${stamp}`,
        slug: `product-${stamp}`,
        brand: '',
        model: '',
        barcode: '',
        description: '',
        price: 1990,
        oldPrice: '',
        stockQuantity: 10,
        lowStockThreshold: 3,
        weightGrams: 200,
        warrantyMonths: 12,
        countryOfOrigin: 'Россия',
        categoryId: defaultCatId,
        isActive: true,
        isOnSale: false,
        isFeatured: false,
      });

      setDynamicAttrs({});
      setRawJson('{}');
    }
    setIsRawJsonMode(false);
    setErrorMsg(null);
  }, [product, categories, isOpen]);

  // Generate slug from category name + brand + model with transliteration
  const handleGenerateSlug = () => {
    const catName = selectedCategory?.name || '';
    const brand = form.brand.trim();
    const model = form.model.trim();

    let baseText = '';
    if (brand || model) {
      baseText = [catName, brand, model].filter(Boolean).join(' ');
    } else if (form.name.trim()) {
      baseText = [catName, form.name.trim()].filter(Boolean).join(' ');
    }

    if (!baseText) return;
    const slugified = transliterate(baseText);
    setForm((prev) => ({ ...prev, slug: slugified }));
  };

  const handleAttrChange = (key: string, value: any) => {
    const updated = { ...dynamicAttrs, [key]: value };
    setDynamicAttrs(updated);
    setRawJson(JSON.stringify(updated, null, 2));
  };

  const toggleRawJsonMode = () => {
    if (!isRawJsonMode) {
      setRawJson(JSON.stringify(dynamicAttrs, null, 2));
      setIsRawJsonMode(true);
    } else {
      try {
        const parsed = JSON.parse(rawJson);
        setDynamicAttrs(parsed);
        setIsRawJsonMode(false);
        setErrorMsg(null);
      } catch (err: any) {
        setErrorMsg('Ошибка парсинга JSON: ' + err.message);
      }
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);

    if (!form.name.trim()) {
      setErrorMsg('Укажите название товара');
      return;
    }
    if (!form.sku.trim()) {
      setErrorMsg('Укажите уникальный артикул (SKU)');
      return;
    }
    if (!form.slug.trim()) {
      setErrorMsg('Укажите URL slug товара');
      return;
    }
    if (form.price === '' || Number(form.price) <= 0) {
      setErrorMsg('Укажите корректную цену товара (> 0)');
      return;
    }
    if (form.stockQuantity === '' || Number(form.stockQuantity) < 0) {
      setErrorMsg('Укажите корректный остаток (>= 0)');
      return;
    }
    if (!form.categoryId) {
      setErrorMsg('Выберите категорию');
      return;
    }

    let finalAttributes: Record<string, any> = {};
    if (isRawJsonMode) {
      try {
        finalAttributes = JSON.parse(rawJson);
      } catch (err: any) {
        setErrorMsg('Некорректный JSON характеристик: ' + err.message);
        return;
      }
    } else {
      // Clean and cast attributes based on schema fields
      const fields = categoryFields;
      for (const [key, val] of Object.entries(dynamicAttrs)) {
        if (val === undefined || val === null || val === '') continue;
        const fieldDef = fields[key];
        const type = fieldDef?.type || 'string';

        if (type === 'integer') {
          const num = parseInt(val, 10);
          if (!isNaN(num)) finalAttributes[key] = num;
        } else if (type === 'number') {
          const num = parseFloat(val);
          if (!isNaN(num)) finalAttributes[key] = num;
        } else if (type === 'boolean') {
          finalAttributes[key] = Boolean(val);
        } else {
          finalAttributes[key] = String(val);
        }
      }
    }

    const payload: ProductRequest = {
      name: form.name.trim(),
      sku: form.sku.trim(),
      slug: form.slug.trim(),
      brand: form.brand.trim() || undefined,
      model: form.model.trim() || undefined,
      barcode: form.barcode.trim() || undefined,
      description: form.description.trim() || undefined,
      price: Number(form.price),
      oldPrice: form.oldPrice !== '' && form.oldPrice !== null ? Number(form.oldPrice) : undefined,
      stockQuantity: Number(form.stockQuantity),
      lowStockThreshold: form.lowStockThreshold !== '' && form.lowStockThreshold !== null ? Number(form.lowStockThreshold) : undefined,
      weightGrams: form.weightGrams !== '' && form.weightGrams !== null ? Number(form.weightGrams) : undefined,
      warrantyMonths: form.warrantyMonths !== '' && form.warrantyMonths !== null ? Number(form.warrantyMonths) : undefined,
      countryOfOrigin: form.countryOfOrigin.trim() || undefined,
      categoryId: Number(form.categoryId),
      isActive: form.isActive,
      isOnSale: form.isOnSale,
      isFeatured: form.isFeatured,
      attributes: Object.keys(finalAttributes).length > 0 ? finalAttributes : undefined,
    };

    setIsSubmitting(true);
    try {
      await onSave(product ? product.id : null, payload);
      onClose();
    } catch (err: any) {
      setErrorMsg(err.message || 'Ошибка сохранения товара');
    } finally {
      setIsSubmitting(false);
    }
  };

  const schemaFieldEntries = Object.entries(categoryFields);

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={product ? 'Редактировать товар' : 'Создать товар'}
      maxWidth="max-w-3xl"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-4 max-h-[82vh] overflow-y-auto pr-1 text-xs">
        {errorMsg && (
          <div className="p-3 rounded-2xl bg-rose-50 border border-rose-200 text-rose-700 text-xs font-medium">
            {errorMsg}
          </div>
        )}

        {/* Section 1: Main Info */}
        <div className="bg-gray-50/70 p-4 rounded-2xl border border-gray-200/80 flex flex-col gap-3">
          <div className="font-bold text-gray-900 text-xs flex items-center gap-1.5">
            <Info className="w-3.5 h-3.5 text-indigo-600" />
            <span>Основная информация</span>
          </div>

          <div>
            <label className="block font-bold text-gray-700 mb-1">Название товара *</label>
            <input
              required
              type="text"
              placeholder="Например: Игровая мышь Logitech G Pro X Superlight"
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              className="w-full px-3.5 py-2.5 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="block font-bold text-gray-700 mb-1">Категория *</label>
              <select
                required
                value={form.categoryId}
                onChange={(e) => setForm({ ...form, categoryId: Number(e.target.value) })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black cursor-pointer font-medium"
              >
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block font-bold text-gray-700 mb-1">Бренд</label>
              <input
                type="text"
                placeholder="Logitech, Razer, Apple"
                value={form.brand}
                onChange={(e) => setForm({ ...form, brand: e.target.value })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
              />
            </div>

            <div>
              <label className="block font-bold text-gray-700 mb-1">Модель</label>
              <input
                type="text"
                placeholder="MX Master 3S, Pro X"
                value={form.model}
                onChange={(e) => setForm({ ...form, model: e.target.value })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="block font-bold text-gray-700 mb-1">SKU (Артикул) *</label>
              <input
                required
                type="text"
                placeholder="LOGI-MX3S-BLK"
                value={form.sku}
                onChange={(e) => setForm({ ...form, sku: e.target.value })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black font-mono text-[11px]"
              />
            </div>

            <div>
              <div className="flex items-center justify-between mb-1">
                <label className="block font-bold text-gray-700">Slug (URL) *</label>
                <button
                  type="button"
                  onClick={handleGenerateSlug}
                  className="text-[10px] text-indigo-600 font-bold hover:underline cursor-pointer flex items-center gap-0.5"
                >
                  <Sparkles className="w-2.5 h-2.5" /> Сгенерировать
                </button>
              </div>
              <input
                required
                type="text"
                placeholder="myshi-logitech-g-pro-x"
                value={form.slug}
                onChange={(e) => setForm({ ...form, slug: e.target.value })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black font-mono text-[11px]"
              />
            </div>

            <div>
              <label className="block font-bold text-gray-700 mb-1">Штрихкод (Barcode)</label>
              <input
                type="text"
                placeholder="5099206103728"
                value={form.barcode}
                onChange={(e) => setForm({ ...form, barcode: e.target.value })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black font-mono text-[11px]"
              />
            </div>
          </div>

          <div>
            <label className="block font-bold text-gray-700 mb-1">Описание товара</label>
            <textarea
              rows={3}
              placeholder="Подробное описание характеристик и преимуществ товара"
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black resize-y"
            />
          </div>
        </div>

        {/* Section 2: Pricing & Stock */}
        <div className="bg-gray-50/70 p-4 rounded-2xl border border-gray-200/80 flex flex-col gap-3">
          <div className="font-bold text-gray-900 text-xs flex items-center gap-1.5">
            <Tag className="w-3.5 h-3.5 text-emerald-600" />
            <span>Цены и складской учёт</span>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
            <div>
              <label className="block font-bold text-gray-700 mb-1">Цена (₽) *</label>
              <input
                required
                type="number"
                step="0.01"
                min="0.01"
                placeholder="1990"
                value={form.price}
                onChange={(e) => setForm({ ...form, price: e.target.value === '' ? '' : Number(e.target.value) })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black font-semibold"
              />
            </div>

            <div>
              <label className="block font-bold text-gray-700 mb-1">Старая цена (₽)</label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                placeholder="2490"
                value={form.oldPrice}
                onChange={(e) => setForm({ ...form, oldPrice: e.target.value === '' ? '' : Number(e.target.value) })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black text-gray-500"
              />
            </div>

            <div>
              <label className="block font-bold text-gray-700 mb-1">Остаток на складе *</label>
              <input
                required
                type="number"
                min="0"
                max="1000000"
                placeholder="10"
                value={form.stockQuantity}
                onChange={(e) => setForm({ ...form, stockQuantity: e.target.value === '' ? '' : Number(e.target.value) })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black font-semibold"
              />
            </div>

            <div>
              <label className="block font-bold text-gray-700 mb-1">Порог низкого остатка</label>
              <input
                type="number"
                min="0"
                placeholder="3"
                value={form.lowStockThreshold}
                onChange={(e) => setForm({ ...form, lowStockThreshold: e.target.value === '' ? '' : Number(e.target.value) })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
              />
            </div>
          </div>
        </div>

        {/* Section 3: Specs & Logistics */}
        <div className="bg-gray-50/70 p-4 rounded-2xl border border-gray-200/80 flex flex-col gap-3">
          <div className="font-bold text-gray-900 text-xs flex items-center gap-1.5">
            <Layers className="w-3.5 h-3.5 text-amber-600" />
            <span>Параметры и происхождение</span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="block font-bold text-gray-700 mb-1">Вес (в граммах)</label>
              <input
                type="number"
                min="0"
                placeholder="141"
                value={form.weightGrams}
                onChange={(e) => setForm({ ...form, weightGrams: e.target.value === '' ? '' : Number(e.target.value) })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
              />
            </div>

            <div>
              <label className="block font-bold text-gray-700 mb-1">Гарантия (месяцев)</label>
              <input
                type="number"
                min="0"
                placeholder="12"
                value={form.warrantyMonths}
                onChange={(e) => setForm({ ...form, warrantyMonths: e.target.value === '' ? '' : Number(e.target.value) })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
              />
            </div>

            <div>
              <label className="block font-bold text-gray-700 mb-1">Страна производства</label>
              <input
                type="text"
                placeholder="Китай, Россия, Германия"
                value={form.countryOfOrigin}
                onChange={(e) => setForm({ ...form, countryOfOrigin: e.target.value })}
                className="w-full px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
              />
            </div>
          </div>
        </div>

        {/* Section 4: Dynamic Category Attributes */}
        <div className="bg-gray-50/70 p-4 rounded-2xl border border-gray-200/80 flex flex-col gap-3">
          <div className="flex items-center justify-between flex-wrap gap-2">
            <div className="font-bold text-gray-900 text-xs flex items-center gap-1.5">
              <Sparkles className="w-3.5 h-3.5 text-indigo-600" />
              <span>Характеристики категории ({selectedCategory?.name || 'Выбранная категория'})</span>
            </div>
            <button
              type="button"
              onClick={toggleRawJsonMode}
              className="px-2.5 py-1 text-[11px] font-bold rounded-xl border border-gray-300 bg-white hover:bg-gray-100 flex items-center gap-1.5 cursor-pointer text-gray-700 transition-colors"
            >
              {isRawJsonMode ? <Sparkles className="w-3 h-3 text-indigo-600" /> : <Code className="w-3 h-3 text-gray-500" />}
              <span>{isRawJsonMode ? 'Форма полей' : 'Прямой JSON'}</span>
            </button>
          </div>

          {isRawJsonMode ? (
            <div>
              <textarea
                rows={6}
                value={rawJson}
                onChange={(e) => setRawJson(e.target.value)}
                className="w-full text-xs font-mono p-3 bg-white border border-gray-200 rounded-2xl focus:outline-none focus:border-black resize-y"
              />
            </div>
          ) : schemaFieldEntries.length === 0 ? (
            <div className="p-3 bg-white border border-dashed border-gray-200 rounded-xl text-gray-400 text-center text-xs">
              В выбранной категории «{selectedCategory?.name || '...'}» пока не заданы характеристики.
              Вы можете настроить схему характеристик во вкладке «Категории» или переключиться в режим «Прямой JSON».
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 bg-white p-3.5 rounded-xl border border-gray-200">
              {schemaFieldEntries.map(([key, def]: [string, any]) => {
                const label = def?.label || key;
                const type = def?.type || 'string';
                const unit = def?.unit ? ` (${def.unit})` : '';
                const isRequired = !!def?.required;
                const currentValue = dynamicAttrs[key] !== undefined ? dynamicAttrs[key] : '';

                if (type === 'boolean') {
                  return (
                    <div key={key} className="flex items-center gap-2 py-2">
                      <label className="flex items-center gap-2 font-bold text-gray-800 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={!!dynamicAttrs[key]}
                          onChange={(e) => handleAttrChange(key, e.target.checked)}
                          className="rounded border-gray-300 text-black focus:ring-black"
                        />
                        <span>{label} {isRequired && <span className="text-rose-500">*</span>}</span>
                      </label>
                    </div>
                  );
                }

                if (type === 'enum') {
                  const options: string[] = Array.isArray(def?.allowed_values) ? def.allowed_values : [];
                  return (
                    <div key={key}>
                      <label className="block font-bold text-gray-700 mb-1">
                        {label}{unit} {isRequired && <span className="text-rose-500">*</span>}
                      </label>
                      <select
                        required={isRequired}
                        value={currentValue}
                        onChange={(e) => handleAttrChange(key, e.target.value)}
                        className="w-full px-3 py-2 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black"
                      >
                        <option value="">-- Выберите вариант --</option>
                        {options.map((opt) => (
                          <option key={opt} value={opt}>
                            {opt}
                          </option>
                        ))}
                      </select>
                    </div>
                  );
                }

                if (type === 'integer' || type === 'number') {
                  return (
                    <div key={key}>
                      <label className="block font-bold text-gray-700 mb-1">
                        {label}{unit} {isRequired && <span className="text-rose-500">*</span>}
                      </label>
                      <input
                        type="number"
                        required={isRequired}
                        step={type === 'integer' ? '1' : 'any'}
                        min={def?.min}
                        max={def?.max}
                        placeholder={def?.min !== undefined ? `от ${def.min}` : ''}
                        value={currentValue}
                        onChange={(e) => handleAttrChange(key, e.target.value === '' ? '' : e.target.value)}
                        className="w-full px-3 py-2 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black"
                      />
                    </div>
                  );
                }

                // Default: string
                return (
                  <div key={key}>
                    <label className="block font-bold text-gray-700 mb-1">
                      {label}{unit} {isRequired && <span className="text-rose-500">*</span>}
                    </label>
                    <input
                      type="text"
                      required={isRequired}
                      placeholder={`Значение для ${label}`}
                      value={currentValue}
                      onChange={(e) => handleAttrChange(key, e.target.value)}
                      className="w-full px-3 py-2 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:border-black"
                    />
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Section 5: Status flags */}
        <div className="flex items-center gap-6 font-semibold px-2 py-1 flex-wrap">
          <label className="flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={form.isActive}
              onChange={(e) => setForm({ ...form, isActive: e.target.checked })}
              className="rounded border-gray-300 text-black focus:ring-black"
            />
            <span>Товар активен (виден в каталоге)</span>
          </label>
          <label className="flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={form.isOnSale}
              onChange={(e) => setForm({ ...form, isOnSale: e.target.checked })}
              className="rounded border-gray-300 text-rose-600 focus:ring-rose-600"
            />
            <span className="text-rose-600">Акция (скидка)</span>
          </label>
          <label className="flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={form.isFeatured}
              onChange={(e) => setForm({ ...form, isFeatured: e.target.checked })}
              className="rounded border-gray-300 text-indigo-600 focus:ring-indigo-600"
            />
            <span className="text-indigo-600">Рекомендованные (в топ)</span>
          </label>
        </div>

        {/* Submit */}
        <button
          type="submit"
          disabled={isSubmitting}
          className="mt-2 w-full py-3.5 rounded-full bg-black text-white font-bold hover:bg-gray-800 transition-colors disabled:opacity-50 cursor-pointer shadow-xs"
        >
          {isSubmitting ? 'Сохранение товара...' : product ? 'Обновить товар' : 'Создать товар'}
        </button>
      </form>
    </Modal>
  );
};
