'use client';

import React, { useState, useEffect } from 'react';
import { Clock, Search, Plus, ShieldCheck, Trash2, RotateCcw, Hourglass } from 'lucide-react';
import { TimeoutRecord } from '@/lib/types';
import { addTimeoutLocal, toggleTimeoutLocal, deleteTimeoutLocal } from '@/lib/tournamentService';

interface TimeoutListTableProps {
  timeouts: TimeoutRecord[];
  isAdmin: boolean;
  onRefresh: () => void;
}

export const TimeoutListTable: React.FC<TimeoutListTableProps> = ({
  timeouts,
  isAdmin,
  onRefresh,
}) => {
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<'active' | 'expired' | 'all'>('active');

  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [newNick, setNewNick] = useState('');
  const [newUuid, setNewUuid] = useState('');
  const [newReason, setNewReason] = useState('');
  const [durationHours, setDurationHours] = useState('72');
  const [customExpiresAt, setCustomExpiresAt] = useState('');
  const [newIssuedBy, setNewIssuedBy] = useState('Судейская коллегия CGC');
  const [submitting, setSubmitting] = useState(false);

  const [nowTime, setNowTime] = useState(Date.now());
  useEffect(() => {
    const timer = setInterval(() => setNowTime(Date.now()), 60000);
    return () => clearInterval(timer);
  }, []);

  const formatRemaining = (expiresAt: string) => {
    const diff = new Date(expiresAt).getTime() - nowTime;
    if (diff <= 0) return 'Истёк';

    const days = Math.floor(diff / (86400 * 1000));
    const hours = Math.floor((diff % (86400 * 1000)) / (3600 * 1000));
    const minutes = Math.floor((diff % (3600 * 1000)) / (60 * 1000));

    if (days > 0) return `${days} дн. ${hours} ч.`;
    if (hours > 0) return `${hours} ч. ${minutes} мин.`;
    return `${minutes} мин.`;
  };

  const filtered = timeouts.filter((t) => {
    const isExpired = new Date(t.expiresAt).getTime() <= nowTime;
    const isActuallyActive = t.active && !isExpired;

    if (filter === 'active' && !isActuallyActive) return false;
    if (filter === 'expired' && isActuallyActive) return false;

    if (!search) return true;
    const q = search.toLowerCase();
    return (
      t.nickname.toLowerCase().includes(q) ||
      t.reason.toLowerCase().includes(q) ||
      (t.uuid && t.uuid.toLowerCase().includes(q))
    );
  });

  const handleToggleActive = (timeout: TimeoutRecord) => {
    toggleTimeoutLocal(timeout.id);
    onRefresh();
  };

  const handleDelete = (id: string) => {
    if (!confirm('Точно удалить запись ограничения?')) return;
    deleteTimeoutLocal(id);
    onRefresh();
  };

  const handleCreateTimeout = (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    addTimeoutLocal({
      nickname: newNick.trim(),
      uuid: newUuid.trim() || undefined,
      reason: newReason.trim(),
      durationHours: customExpiresAt ? undefined : Number(durationHours),
      customExpiresAt: customExpiresAt || undefined,
      issuedBy: newIssuedBy.trim(),
    });
    setIsAddModalOpen(false);
    setNewNick('');
    setNewUuid('');
    setNewReason('');
    setCustomExpiresAt('');
    setSubmitting(false);
    onRefresh();
  };

  const activeCount = timeouts.filter(
    (t) => t.active && new Date(t.expiresAt).getTime() > nowTime
  ).length;

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 bg-slate-900/60 p-5 rounded-2xl border border-slate-800">
        <div>
          <div className="flex items-center gap-2">
            <div className="p-2 rounded-xl bg-blue-500/10 text-blue-400 border border-blue-500/20">
              <Clock className="w-5 h-5" />
            </div>
            <h2 className="text-xl font-black text-white">Лист ограниченных временно</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1 max-w-xl">
            Игроки с временными блокировками (кулдауны, дисквалификации на определенный срок). По окончании таймера ограничение снимается автоматически.
          </p>
        </div>

        {isAdmin && (
          <button
            onClick={() => setIsAddModalOpen(true)}
            className="flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-gradient-to-r from-blue-600 to-indigo-700 hover:from-blue-500 hover:to-indigo-600 text-white font-bold text-xs uppercase tracking-wider shadow-lg shadow-blue-950/50 transition-all shrink-0"
          >
            <Plus className="w-4 h-4" />
            <span>Выдать ограничение (Time-out)</span>
          </button>
        )}
      </div>

      {/* Controls */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Поиск по нику или причине ограничения..."
            className="w-full pl-10 pr-4 py-2 rounded-xl bg-slate-900 border border-slate-800 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-blue-500"
          />
        </div>

        <div className="flex items-center gap-1 p-1 rounded-xl bg-slate-900 border border-slate-800 self-start sm:self-auto text-xs">
          <button
            onClick={() => setFilter('active')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all ${
              filter === 'active'
                ? 'bg-blue-500/20 text-blue-400 border border-blue-500/30'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            Действующие ({activeCount})
          </button>
          <button
            onClick={() => setFilter('expired')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all ${
              filter === 'expired'
                ? 'bg-slate-800 text-slate-200'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            Истёкшие ({timeouts.length - activeCount})
          </button>
          <button
            onClick={() => setFilter('all')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all ${
              filter === 'all'
                ? 'bg-slate-800 text-slate-200'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            Все ({timeouts.length})
          </button>
        </div>
      </div>

      {/* Table */}
      <div className="rounded-2xl border border-slate-800 bg-slate-900/60 overflow-hidden shadow-xl">
        {filtered.length === 0 ? (
          <div className="py-12 text-center text-slate-500 text-xs">
            Записей временных ограничений не найдено.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-950/80 text-slate-400 uppercase text-[10px] tracking-wider border-b border-slate-800">
                <tr>
                  <th className="py-3 px-4">Игрок</th>
                  <th className="py-3 px-4">Причина</th>
                  <th className="py-3 px-4">Выдано</th>
                  <th className="py-3 px-4">Действует до</th>
                  <th className="py-3 px-4">Осталось</th>
                  <th className="py-3 px-4">Статус</th>
                  {isAdmin && <th className="py-3 px-4 text-right">Действия</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/60">
                {filtered.map((t) => {
                  const isExpired = new Date(t.expiresAt).getTime() <= nowTime;
                  const isEffectiveActive = t.active && !isExpired;

                  return (
                    <tr key={t.id} className="hover:bg-slate-850/40 transition-colors">
                      <td className="py-3 px-4">
                        <div className="flex items-center gap-3">
                          <img
                            src={`https://mc-heads.net/avatar/${t.nickname}/36`}
                            alt={t.nickname}
                            className="w-9 h-9 rounded-lg bg-slate-950 border border-slate-800 shrink-0"
                            onError={(e) => {
                              (e.target as HTMLElement).style.display = 'none';
                            }}
                          />
                          <div>
                            <div className="font-bold text-white font-mono text-sm">
                              {t.nickname}
                            </div>
                            <div className="text-[10px] text-slate-500 font-mono">
                              Судья: {t.issuedBy}
                            </div>
                          </div>
                        </div>
                      </td>

                      <td className="py-3 px-4 max-w-xs sm:max-w-md">
                        <span className="font-medium text-slate-200">{t.reason}</span>
                      </td>

                      <td className="py-3 px-4 text-slate-400 whitespace-nowrap">
                        {new Date(t.issuedAt).toLocaleDateString('ru-RU', {
                          day: 'numeric',
                          month: 'short',
                        })}
                      </td>

                      <td className="py-3 px-4 text-slate-300 whitespace-nowrap font-mono text-[11px]">
                        {new Date(t.expiresAt).toLocaleString('ru-RU', {
                          day: 'numeric',
                          month: 'short',
                          hour: '2-digit',
                          minute: '2-digit',
                        })}
                      </td>

                      <td className="py-3 px-4 whitespace-nowrap">
                        {isEffectiveActive ? (
                          <span className="inline-flex items-center gap-1 text-amber-300 font-semibold text-[11px]">
                            <Hourglass className="w-3.5 h-3.5 animate-spin" />
                            <span>{formatRemaining(t.expiresAt)}</span>
                          </span>
                        ) : (
                          <span className="text-slate-500 text-[11px]">Истёк</span>
                        )}
                      </td>

                      <td className="py-3 px-4 whitespace-nowrap">
                        {isEffectiveActive ? (
                          <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold bg-blue-500/10 text-blue-400 border border-blue-500/30">
                            <span className="w-1.5 h-1.5 rounded-full bg-blue-400 animate-pulse" />
                            <span>Ограничен</span>
                          </span>
                        ) : !t.active ? (
                          <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-500/10 text-emerald-400 border border-emerald-500/30">
                            <ShieldCheck className="w-3 h-3" />
                            <span>Амнистирован</span>
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold bg-slate-800 text-slate-400 border border-slate-700">
                            <span>Срок вышел</span>
                          </span>
                        )}
                      </td>

                      {isAdmin && (
                        <td className="py-3 px-4 text-right whitespace-nowrap">
                          <div className="flex items-center justify-end gap-1.5">
                            {isEffectiveActive && (
                              <button
                                onClick={() => handleToggleActive(t)}
                                className="px-2.5 py-1.5 rounded-lg bg-emerald-500/10 hover:bg-emerald-500/20 text-emerald-300 border border-emerald-500/30 text-xs font-semibold flex items-center gap-1 transition-colors"
                                title="Снять ограничение досрочно"
                              >
                                <ShieldCheck className="w-3.5 h-3.5" />
                                <span>Амнистия</span>
                              </button>
                            )}

                            {!t.active && (
                              <button
                                onClick={() => handleToggleActive(t)}
                                className="p-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 border border-slate-700 text-xs"
                                title="Возобновить ограничение"
                              >
                                <RotateCcw className="w-3.5 h-3.5" />
                              </button>
                            )}

                            <button
                              onClick={() => handleDelete(t.id)}
                              className="p-1.5 rounded-lg bg-slate-800 hover:bg-rose-950 text-slate-400 hover:text-rose-400 border border-slate-700 transition-colors"
                              title="Удалить запись"
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                            </button>
                          </div>
                        </td>
                      )}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Modal */}
      {isAddModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm">
          <div className="w-full max-w-lg bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-2xl">
            <h3 className="text-lg font-black text-white flex items-center gap-2">
              <Clock className="w-5 h-5 text-blue-400" />
              <span>Выдать временное ограничение</span>
            </h3>
            <p className="text-xs text-slate-400 mt-1">
              На время действия ограничения игрок не сможет зарегистрироваться на турниры.
            </p>

            <form onSubmit={handleCreateTimeout} className="mt-4 space-y-3.5">
              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1">
                  Игровой никнейм (Minecraft) <span className="text-blue-400">*</span>
                </label>
                <input
                  type="text"
                  required
                  value={newNick}
                  onChange={(e) => setNewNick(e.target.value)}
                  placeholder="Никнейм нарушителя"
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white font-mono focus:outline-none focus:border-blue-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1">
                  Причина ограничения <span className="text-blue-400">*</span>
                </label>
                <input
                  type="text"
                  required
                  value={newReason}
                  onChange={(e) => setNewReason(e.target.value)}
                  placeholder="Например: Неявка на матч / лив во время игры"
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-blue-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                  Срок ограничения
                </label>
                <div className="grid grid-cols-4 gap-2 mb-2 text-xs">
                  {[
                    { label: '24 часа', hours: '24' },
                    { label: '3 дня', hours: '72' },
                    { label: '7 дней', hours: '168' },
                    { label: '14 дней', hours: '336' },
                  ].map((p) => (
                    <button
                      type="button"
                      key={p.hours}
                      onClick={() => {
                        setDurationHours(p.hours);
                        setCustomExpiresAt('');
                      }}
                      className={`py-1.5 px-2 rounded-lg font-semibold border transition-all ${
                        durationHours === p.hours && !customExpiresAt
                          ? 'bg-blue-600 text-white border-blue-500'
                          : 'bg-slate-950 text-slate-400 border-slate-800 hover:text-white'
                      }`}
                    >
                      {p.label}
                    </button>
                  ))}
                </div>

                <div className="pt-1">
                  <span className="text-[10px] text-slate-500">Или указать точную дату и время:</span>
                  <input
                    type="datetime-local"
                    value={customExpiresAt}
                    onChange={(e) => setCustomExpiresAt(e.target.value)}
                    className="w-full mt-1 px-3 py-1.5 rounded-lg bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-blue-500"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">
                  Кем выдано
                </label>
                <input
                  type="text"
                  value={newIssuedBy}
                  onChange={(e) => setNewIssuedBy(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-blue-500"
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setIsAddModalOpen(false)}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-400 hover:text-white transition-colors"
                >
                  Отмена
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-4 py-2 rounded-xl bg-blue-600 hover:bg-blue-500 text-white font-bold text-xs uppercase tracking-wider transition-colors disabled:opacity-50"
                >
                  {submitting ? 'Сохранение...' : 'Установить ограничение'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
