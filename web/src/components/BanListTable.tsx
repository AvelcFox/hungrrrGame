'use client';

import React, { useState } from 'react';
import { ShieldAlert, Search, Plus, Check, RotateCcw, Trash2, ExternalLink, ShieldCheck } from 'lucide-react';
import { BanRecord } from '@/lib/types';
import { addBanLocal, toggleBanLocal, deleteBanLocal } from '@/lib/tournamentService';

interface BanListTableProps {
  bans: BanRecord[];
  isAdmin: boolean;
  onRefresh: () => void;
}

export const BanListTable: React.FC<BanListTableProps> = ({ bans, isAdmin, onRefresh }) => {
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<'all' | 'active' | 'inactive'>('active');

  // New Ban Modal state
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [newNick, setNewNick] = useState('');
  const [newUuid, setNewUuid] = useState('');
  const [newReason, setNewReason] = useState('');
  const [newBannedBy, setNewBannedBy] = useState('Судейская коллегия CGC');
  const [newEvidence, setNewEvidence] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const filtered = bans.filter((b) => {
    if (filter === 'active' && !b.active) return false;
    if (filter === 'inactive' && b.active) return false;
    if (!search) return true;
    const q = search.toLowerCase();
    return (
      b.nickname.toLowerCase().includes(q) ||
      b.reason.toLowerCase().includes(q) ||
      (b.uuid && b.uuid.toLowerCase().includes(q))
    );
  });

  const handleToggleStatus = (ban: BanRecord) => {
    toggleBanLocal(ban.id);
    onRefresh();
  };

  const handleDelete = (id: string) => {
    if (!confirm('Точно удалить запись из реестра?')) return;
    deleteBanLocal(id);
    onRefresh();
  };

  const handleCreateBan = (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    addBanLocal({
      nickname: newNick.trim(),
      uuid: newUuid.trim() || undefined,
      reason: newReason.trim(),
      bannedBy: newBannedBy.trim() || 'Судейская коллегия CGC',
      evidence: newEvidence.trim() || undefined,
    });
    setIsAddModalOpen(false);
    setNewNick('');
    setNewUuid('');
    setNewReason('');
    setNewEvidence('');
    setSubmitting(false);
    onRefresh();
  };

  return (
    <div className="space-y-6">
      {/* Header section */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 bg-slate-900/60 p-5 rounded-2xl border border-slate-800">
        <div>
          <div className="flex items-center gap-2">
            <div className="p-2 rounded-xl bg-rose-500/10 text-rose-400 border border-rose-500/20">
              <ShieldAlert className="w-5 h-5" />
            </div>
            <h2 className="text-xl font-black text-white">Реестр перманентных банов</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1 max-w-xl">
            Официальный черный список игроков, заблокированных за читы, неспортивное поведение, тиминг и саботаж. Игроки из этого списка автоматически блокируются при подаче заявок на все турниры.
          </p>
        </div>

        {isAdmin && (
          <button
            onClick={() => setIsAddModalOpen(true)}
            className="flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-gradient-to-r from-rose-600 to-red-700 hover:from-rose-500 hover:to-red-600 text-white font-bold text-xs uppercase tracking-wider shadow-lg shadow-rose-950/50 transition-all shrink-0"
          >
            <Plus className="w-4 h-4" />
            <span>Выдать перманентный бан</span>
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
            placeholder="Поиск по нику, причине или UUID..."
            className="w-full pl-10 pr-4 py-2 rounded-xl bg-slate-900 border border-slate-800 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-rose-500"
          />
        </div>

        <div className="flex items-center gap-1 p-1 rounded-xl bg-slate-900 border border-slate-800 self-start sm:self-auto text-xs">
          <button
            onClick={() => setFilter('active')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all ${
              filter === 'active'
                ? 'bg-rose-500/20 text-rose-400 border border-rose-500/30'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            Активные ({bans.filter((b) => b.active).length})
          </button>
          <button
            onClick={() => setFilter('inactive')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all ${
              filter === 'inactive'
                ? 'bg-slate-800 text-slate-200'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            Снятые ({bans.filter((b) => !b.active).length})
          </button>
          <button
            onClick={() => setFilter('all')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all ${
              filter === 'all'
                ? 'bg-slate-800 text-slate-200'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            Все ({bans.length})
          </button>
        </div>
      </div>

      {/* Table */}
      <div className="rounded-2xl border border-slate-800 bg-slate-900/60 overflow-hidden shadow-xl">
        {filtered.length === 0 ? (
          <div className="py-12 text-center text-slate-500 text-xs">
            Записей в бан-листе не найдено.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-950/80 text-slate-400 uppercase text-[10px] tracking-wider border-b border-slate-800">
                <tr>
                  <th className="py-3 px-4">Игрок</th>
                  <th className="py-3 px-4">Причина блокировки</th>
                  <th className="py-3 px-4">Кем выдан</th>
                  <th className="py-3 px-4">Дата</th>
                  <th className="py-3 px-4">Статус</th>
                  {isAdmin && <th className="py-3 px-4 text-right">Управление</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/60">
                {filtered.map((ban) => (
                  <tr
                    key={ban.id}
                    className="hover:bg-slate-850/40 transition-colors group"
                  >
                    <td className="py-3 px-4">
                      <div className="flex items-center gap-3">
                        <img
                          src={`https://mc-heads.net/avatar/${ban.nickname}/36`}
                          alt={ban.nickname}
                          className="w-9 h-9 rounded-lg bg-slate-950 border border-slate-800 shrink-0"
                          onError={(e) => {
                            (e.target as HTMLElement).style.display = 'none';
                          }}
                        />
                        <div>
                          <div className="font-bold text-white font-mono text-sm">
                            {ban.nickname}
                          </div>
                          {ban.uuid && (
                            <div className="text-[10px] text-slate-500 font-mono">
                              {ban.uuid}
                            </div>
                          )}
                        </div>
                      </div>
                    </td>

                    <td className="py-3 px-4 max-w-xs sm:max-w-md">
                      <div className="font-medium text-slate-200">{ban.reason}</div>
                      {ban.evidence && (
                        <div className="flex items-center gap-1 text-[11px] text-indigo-400 mt-1">
                          <ExternalLink className="w-3 h-3" />
                          <span>Доказательства: {ban.evidence}</span>
                        </div>
                      )}
                    </td>

                    <td className="py-3 px-4 text-slate-400">
                      <span className="px-2 py-0.5 rounded bg-slate-950 border border-slate-800 text-[11px]">
                        {ban.bannedBy}
                      </span>
                    </td>

                    <td className="py-3 px-4 text-slate-400 whitespace-nowrap">
                      {new Date(ban.bannedAt).toLocaleDateString('ru-RU', {
                        day: 'numeric',
                        month: 'short',
                        year: 'numeric',
                      })}
                    </td>

                    <td className="py-3 px-4 whitespace-nowrap">
                      {ban.active ? (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold bg-rose-500/10 text-rose-400 border border-rose-500/30">
                          <span className="w-1.5 h-1.5 rounded-full bg-rose-500 animate-pulse" />
                          <span>Перманент</span>
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold bg-slate-800 text-slate-400 border border-slate-700">
                          <ShieldCheck className="w-3 h-3 text-slate-400" />
                          <span>Амнистирован</span>
                        </span>
                      )}
                    </td>

                    {isAdmin && (
                      <td className="py-3 px-4 text-right whitespace-nowrap">
                        <div className="flex items-center justify-end gap-1.5">
                          <button
                            onClick={() => handleToggleStatus(ban)}
                            className={`p-1.5 rounded-lg border text-xs font-semibold flex items-center gap-1 transition-colors ${
                              ban.active
                                ? 'bg-slate-800 hover:bg-slate-700 text-emerald-400 border-slate-700'
                                : 'bg-rose-500/10 hover:bg-rose-500/20 text-rose-400 border-rose-500/30'
                            }`}
                            title={ban.active ? 'Снять блокировку (Амнистия)' : 'Вернуть блокировку'}
                          >
                            {ban.active ? <RotateCcw className="w-3.5 h-3.5" /> : <Check className="w-3.5 h-3.5" />}
                            <span className="hidden sm:inline">
                              {ban.active ? 'Снять бан' : 'Возобновить'}
                            </span>
                          </button>

                          <button
                            onClick={() => handleDelete(ban.id)}
                            className="p-1.5 rounded-lg bg-slate-800 hover:bg-rose-950 text-slate-400 hover:text-rose-400 border border-slate-700 transition-colors"
                            title="Удалить запись"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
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
              <ShieldAlert className="w-5 h-5 text-rose-500" />
              <span>Выдать перманентный бан в реестр</span>
            </h3>
            <p className="text-xs text-slate-400 mt-1">
              Игрок потеряет возможность участвовать во всех турнирах и лигах CGC.
            </p>

            <form onSubmit={handleCreateBan} className="mt-4 space-y-3.5">
              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1">
                  Игровой никнейм (Minecraft) <span className="text-rose-400">*</span>
                </label>
                <input
                  type="text"
                  required
                  value={newNick}
                  onChange={(e) => setNewNick(e.target.value)}
                  placeholder="Точный никнейм нарушителя"
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white font-mono focus:outline-none focus:border-rose-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1">
                  Причина блокировки <span className="text-rose-400">*</span>
                </label>
                <input
                  type="text"
                  required
                  value={newReason}
                  onChange={(e) => setNewReason(e.target.value)}
                  placeholder="Например: Использование KillAura на турнирном матче"
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-rose-500"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-400 mb-1">
                    Кем выдан
                  </label>
                  <input
                    type="text"
                    value={newBannedBy}
                    onChange={(e) => setNewBannedBy(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-rose-500"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-400 mb-1">
                    UUID игрока (опционально)
                  </label>
                  <input
                    type="text"
                    value={newUuid}
                    onChange={(e) => setNewUuid(e.target.value)}
                    placeholder="xxxxxxxx-xxxx-xxxx..."
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white font-mono focus:outline-none focus:border-rose-500"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">
                  Доказательства / Номер реплея
                </label>
                <input
                  type="text"
                  value={newEvidence}
                  onChange={(e) => setNewEvidence(e.target.value)}
                  placeholder="Например: Реплей cgc-match-9912 (таймкод 08:15)"
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-rose-500"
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
                  className="px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-500 text-white font-bold text-xs uppercase tracking-wider transition-colors disabled:opacity-50"
                >
                  {submitting ? 'Сохранение...' : 'Занести в бан-лист'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
