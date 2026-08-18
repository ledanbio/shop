import React from 'react';
import { Search, SlidersHorizontal, ChevronDown } from 'lucide-react';

interface TagChipsProps {
  searchQuery: string;
  onSearchChange: (query: string) => void;
  activeTag: string | null;
  onSelectTag: (tagId: string | null) => void;
  onToggleSidebar?: () => void;
}

export const TagChips: React.FC<TagChipsProps> = ({
  searchQuery,
  onSearchChange,
  activeTag,
  onSelectTag,
  onToggleSidebar,
}) => {
  const tags = [
    { id: 'hot', label: 'Hot Right Now', icon: '🔥' },
    { id: 'new', label: 'New & Noteworthy', icon: '⭐' },
    { id: 'pro', label: 'Included with Pro', icon: '✦' },
    { id: 'bestsellers', label: 'Sales & Marketing', icon: '📈' },
    { id: 'popular', label: 'Prospecting & Sales', icon: '✨' },
  ];

  return (
    <div className="flex flex-col gap-3.5 mb-6">
      {/* Big Search Input Bar */}
      <div className="flex items-center gap-2">
        <div className="flex-1 flex items-center bg-white rounded-2xl border border-gray-200/80 px-4 py-3 shadow-xs focus-within:border-black focus-within:ring-2 focus-within:ring-black/5 transition-all">
          <Search className="w-5 h-5 text-gray-400 shrink-0 mr-3" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => onSearchChange(e.target.value)}
            placeholder="Search 2,115 agents, use cases, categories..."
            className="w-full text-sm bg-transparent placeholder:text-gray-400 focus:outline-none text-gray-900 font-medium"
          />
          <div className="hidden sm:flex items-center gap-1.5 ml-2">
            <kbd className="px-2 py-0.5 bg-gray-100 text-gray-500 rounded-md text-[11px] font-semibold border border-gray-200">
              ⌘ K
            </kbd>
          </div>
        </div>

        {/* Sidebar Filter Toggle Button (Mobile/Tablet and quick toggle) */}
        {onToggleSidebar && (
          <button
            onClick={onToggleSidebar}
            title="Фильтры"
            className="h-12 w-12 rounded-2xl bg-white border border-gray-200/80 flex items-center justify-center text-gray-700 hover:text-black hover:border-gray-300 shadow-xs cursor-pointer transition-colors"
          >
            <SlidersHorizontal className="w-5 h-5" />
          </button>
        )}
      </div>

      {/* Horizontal Pill Tags Row */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1 no-scrollbar">
        {tags.map((t) => {
          const isActive = activeTag === t.id;
          return (
            <button
              key={t.id}
              onClick={() => onSelectTag(isActive ? null : t.id)}
              className={`px-4 py-2 rounded-2xl text-xs font-semibold whitespace-nowrap border transition-all duration-150 flex items-center gap-1.5 cursor-pointer shadow-2xs ${
                isActive
                  ? 'bg-black text-white border-black shadow-xs'
                  : 'bg-white text-gray-700 border-gray-200/80 hover:border-gray-300 hover:bg-gray-50'
              }`}
            >
              <span>{t.icon}</span>
              <span>{t.label}</span>
            </button>
          );
        })}

        {/* More Dropdown Button */}
        <button
          onClick={() => onSelectTag(null)}
          className="px-3.5 py-2 rounded-2xl text-xs font-semibold whitespace-nowrap bg-white text-gray-600 border border-gray-200/80 hover:border-gray-300 hover:bg-gray-50 transition-colors flex items-center gap-1 cursor-pointer shadow-2xs"
        >
          <span>More</span>
          <ChevronDown className="w-3.5 h-3.5 text-gray-400" />
        </button>
      </div>
    </div>
  );
};
