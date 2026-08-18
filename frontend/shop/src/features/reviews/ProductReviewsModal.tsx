import React, { useState, useEffect } from 'react';
import { Star, MessageSquare, Send } from 'lucide-react';
import { Modal } from '../../shared/ui/Modal';
import { api } from '../../shared/api/client';
import { useAuth } from '../../shared/context/AuthContext';
import { useNotification } from '../../shared/context/NotificationContext';
import type { ReviewResponse, ProductResponse, CreateReviewRequest } from '../../shared/types';

interface ProductReviewsModalProps {
  product: ProductResponse | null;
  isOpen: boolean;
  onClose: () => void;
  initialOrderId?: number | null;
}

export const ProductReviewsModal: React.FC<ProductReviewsModalProps> = ({
  product,
  isOpen,
  onClose,
  initialOrderId,
}) => {
  const { isAuthenticated, openAuthModal } = useAuth();
  const { showNotification } = useNotification();

  const [reviews, setReviews] = useState<ReviewResponse[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const [showAddForm, setShowAddForm] = useState(!!initialOrderId);

  // Form state
  const [rating, setRating] = useState(5);
  const [title, setTitle] = useState('');
  const [text, setText] = useState('');
  const [orderId, setOrderId] = useState<string>(initialOrderId ? String(initialOrderId) : '');
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (product && isOpen) {
      loadReviews();
      if (initialOrderId) {
        setOrderId(String(initialOrderId));
        setShowAddForm(true);
      }
    }
  }, [product, isOpen, initialOrderId]);

  const loadReviews = async () => {
    if (!product) return;
    setIsLoading(true);
    try {
      const res = await api.reviews.getByProduct(product.id, 0, 50);
      setReviews(res.content || []);
    } catch {
      setReviews([]);
    } finally {
      setIsLoading(false);
    }
  };

  const handleSubmitReview = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!product) return;

    if (!isAuthenticated) {
      showNotification('Войдите в аккаунт, чтобы оставить отзыв', 'info');
      openAuthModal('login');
      return;
    }

    const numOrderId = Number(orderId);
    if (!numOrderId || isNaN(numOrderId)) {
      showNotification('Укажите корректный номер завершённого заказа', 'error');
      return;
    }

    if (!text.trim()) {
      showNotification('Напишите текст отзыва', 'error');
      return;
    }

    setIsSubmitting(true);
    try {
      const req: CreateReviewRequest = {
        rating,
        title: title.trim() || undefined,
        text: text.trim(),
        orderId: numOrderId,
      };

      await api.reviews.create(product.id, req);
      showNotification('Отзыв успешно отправлен на модерацию!', 'success');
      setTitle('');
      setText('');
      setShowAddForm(false);
      await loadReviews();
    } catch (err: any) {
      showNotification(err.message || 'Ошибка отправки отзыва', 'error');
    } finally {
      setIsSubmitting(false);
    }
  };

  if (!product) return null;

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={`Отзывы: ${product.name}`}
      maxWidth="max-w-xl"
    >
      <div className="flex flex-col gap-5">
        {/* Top Summary Row */}
        <div className="flex items-center justify-between pb-3 border-b border-gray-100">
          <div className="flex items-center gap-2">
            <MessageSquare className="w-4 h-4 text-gray-500" />
            <span className="text-xs font-bold text-gray-900">
              {reviews.length > 0 ? `${reviews.length} отзывов` : 'Пока нет отзывов'}
            </span>
          </div>

          <button
            onClick={() => setShowAddForm(!showAddForm)}
            className="text-xs font-bold text-indigo-600 hover:text-indigo-800 transition-colors cursor-pointer"
          >
            {showAddForm ? 'Скрыть форму' : '+ Написать отзыв'}
          </button>
        </div>

        {/* Add Review Form */}
        {showAddForm && (
          <form
            onSubmit={handleSubmitReview}
            className="bg-gray-50/80 rounded-2xl border border-gray-200/80 p-4 flex flex-col gap-3 animate-in fade-in"
          >
            <h4 className="text-xs font-bold text-gray-900">Новый отзыв</h4>

            {/* Star Rating selector */}
            <div>
              <label className="block text-[11px] font-medium text-gray-600 mb-1">Оценка *</label>
              <div className="flex items-center gap-1">
                {[1, 2, 3, 4, 5].map((s) => (
                  <button
                    key={s}
                    type="button"
                    onClick={() => setRating(s)}
                    className="p-1 text-gray-300 hover:text-amber-400 cursor-pointer"
                  >
                    <Star
                      className={`w-5 h-5 ${
                        s <= rating ? 'fill-amber-400 text-amber-400' : 'text-gray-300'
                      }`}
                    />
                  </button>
                ))}
              </div>
            </div>

            {/* Order ID */}
            <div>
              <label className="block text-[11px] font-medium text-gray-600 mb-1">
                Номер заказа (ID) *
              </label>
              <input
                type="number"
                required
                placeholder="1001"
                value={orderId}
                onChange={(e) => setOrderId(e.target.value)}
                className="w-full text-xs px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
              />
            </div>

            {/* Title */}
            <div>
              <label className="block text-[11px] font-medium text-gray-600 mb-1">
                Заголовок отзыва
              </label>
              <input
                type="text"
                placeholder="Отличный продукт"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                className="w-full text-xs px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black"
              />
            </div>

            {/* Text */}
            <div>
              <label className="block text-[11px] font-medium text-gray-600 mb-1">
                Текст отзыва *
              </label>
              <textarea
                required
                rows={3}
                placeholder="Поделитесь вашими впечатлениями..."
                value={text}
                onChange={(e) => setText(e.target.value)}
                className="w-full text-xs px-3 py-2 bg-white border border-gray-200 rounded-xl focus:outline-none focus:border-black resize-none"
              />
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="py-2.5 rounded-full bg-black text-white text-xs font-bold hover:bg-gray-800 transition-colors disabled:opacity-50 cursor-pointer flex items-center justify-center gap-1.5 shadow-2xs"
            >
              <Send className="w-3.5 h-3.5" />
              <span>{isSubmitting ? 'Отправка...' : 'Опубликовать отзыв'}</span>
            </button>
          </form>
        )}

        {/* Reviews List */}
        {isLoading ? (
          <div className="space-y-3">
            {[...Array(2)].map((_, i) => (
              <div key={i} className="h-20 bg-gray-50 rounded-2xl animate-pulse" />
            ))}
          </div>
        ) : reviews.length === 0 ? (
          <div className="text-center py-8 text-gray-400 text-xs">
            Будьте первым, кто оставит отзыв о данном товаре!
          </div>
        ) : (
          <div className="space-y-3 max-h-80 overflow-y-auto pr-1">
            {reviews.map((r) => (
              <div
                key={r.id}
                className="p-3.5 bg-gray-50 rounded-2xl border border-gray-100 flex flex-col gap-1.5"
              >
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-1.5">
                    <span className="text-xs font-bold text-gray-900">{r.authorName}</span>
                    <span className="text-[10px] text-gray-400">
                      {new Date(r.createdAt).toLocaleDateString('ru-RU')}
                    </span>
                  </div>

                  <div className="flex items-center gap-0.5">
                    {[...Array(5)].map((_, idx) => (
                      <Star
                        key={idx}
                        className={`w-3 h-3 ${
                          idx < r.rating
                            ? 'fill-amber-400 text-amber-400'
                            : 'text-gray-300'
                        }`}
                      />
                    ))}
                  </div>
                </div>

                {r.title && <h5 className="text-xs font-bold text-gray-800">{r.title}</h5>}
                <p className="text-xs text-gray-600 leading-relaxed">{r.text}</p>
              </div>
            ))}
          </div>
        )}
      </div>
    </Modal>
  );
};
