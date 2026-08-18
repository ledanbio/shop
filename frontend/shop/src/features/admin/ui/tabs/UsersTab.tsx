import React from 'react';
import { Trash2 } from 'lucide-react';
import type { AdminUserResponse } from '../../../../shared/types';

interface UsersTabProps {
  users: AdminUserResponse[];
  isLoading: boolean;
  onPromote: (id: number) => void;
  onDemote: (id: number) => void;
  onDelete: (id: number) => void;
}

export const UsersTab: React.FC<UsersTabProps> = ({
  users,
  isLoading,
  onPromote,
  onDemote,
  onDelete,
}) => {
  return (
    <div className="bg-white rounded-3xl border border-gray-200/80 p-6 shadow-xs flex flex-col gap-4">
      <h2 className="text-base font-bold text-gray-900">Пользователи системы</h2>

      <div className="overflow-x-auto">
        <table className="w-full text-left text-xs border-collapse">
          <thead>
            <tr className="border-b border-gray-100 text-gray-400 uppercase tracking-wider font-bold">
              <th className="py-3 px-3">ID</th>
              <th className="py-3 px-3">Имя и Фамилия</th>
              <th className="py-3 px-3">Email</th>
              <th className="py-3 px-3">Роль</th>
              <th className="py-3 px-3 text-right">Действия</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {isLoading ? (
              <tr><td colSpan={5} className="py-8 text-center text-gray-400">Загрузка пользователей...</td></tr>
            ) : users.length === 0 ? (
              <tr><td colSpan={5} className="py-8 text-center text-gray-400">Пользователи не найдены</td></tr>
            ) : (
              users.map((u) => (
                <tr key={u.id} className="hover:bg-gray-50/70 transition-colors">
                  <td className="py-3 px-3 font-mono text-gray-400">#{u.id}</td>
                  <td className="py-3 px-3 font-bold text-gray-900">{u.firstName} {u.lastName}</td>
                  <td className="py-3 px-3 text-gray-600">{u.email}</td>
                  <td className="py-3 px-3">
                    <span
                      className={`text-[10px] font-bold px-2.5 py-0.5 rounded-full border ${
                        u.role === 'ADMIN'
                          ? 'bg-purple-50 text-purple-700 border-purple-200'
                          : 'bg-gray-100 text-gray-600 border-gray-200'
                      }`}
                    >
                      {u.role}
                    </span>
                  </td>
                  <td className="py-3 px-3 text-right">
                    <div className="flex items-center justify-end gap-2">
                      {u.role === 'ADMIN' ? (
                        <button
                          onClick={() => onDemote(u.id)}
                          className="px-2.5 py-1 rounded-lg border border-gray-200 hover:bg-gray-100 text-xs text-gray-700 transition-colors cursor-pointer"
                        >
                          Снять админа
                        </button>
                      ) : (
                        <button
                          onClick={() => onPromote(u.id)}
                          className="px-2.5 py-1 rounded-lg bg-indigo-50 border border-indigo-200 hover:bg-indigo-100 text-indigo-700 font-bold text-xs transition-colors cursor-pointer"
                        >
                          Назначить админом
                        </button>
                      )}

                      <button
                        onClick={() => onDelete(u.id)}
                        className="p-1 text-rose-500 hover:bg-rose-50 rounded-lg transition-colors cursor-pointer"
                        title="Удалить"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};
