'use client';

import React, { useState } from 'react';
import { LayoutDashboard, Check, X, Trophy, Settings, Download, Upload, RotateCcw, Swords, Users, Play, ShieldAlert } from 'lucide-react';
import { CurrentEvent, TeamRoster } from '@/lib/types';
import {
  updateCurrentEvent,
  setTeamStatus,
  deleteTeam,
  exportDatabaseJson,
  importDatabaseJson,
  resetStoredData,
} from '@/lib/tournamentService';

interface AdminPanelProps {
  event: CurrentEvent;
  teams: TeamRoster[];
  onRefresh: () => void;
}

export const AdminPanel: React.FC<AdminPanelProps> = ({ event, teams, onRefresh }) => {
  const [title, setTitle] = useState(event.title);
  const [status, setStatus] = useState(event.status);
  const [maxSlots, setMaxSlots] = useState(String(event.maxSlots));
  const [prizePool, setPrizePool] = useState(event.prizePool);
  const [rules, setRules] = useState(event.rules);
  const [savedNotice, setSavedNotice] = useState(false);

  const pendingTeams = teams.filter((t) => t.status === 'pending');
  const approvedTeams = teams.filter((t) => t.status === 'approved');

  const handleSaveEvent = (e: React.FormEvent) => {
    e.preventDefault();
    updateCurrentEvent({
      title: title.trim(),
      status,
      maxSlots: Number(maxSlots) || 16,
      prizePool: prizePool.trim(),
      rules: rules.trim(),
    });
    setSavedNotice(true);
    setTimeout(() => setSavedNotice(false), 2000);
    onRefresh();
  };

  const handleApprove = (id: string) => {
    setTeamStatus(id, 'approved');
    onRefresh();
  };

  const handleReject = (id: string) => {
    const reason = prompt('Причина отклонения команды:');
    if (reason !== null) {
      setTeamStatus(id, 'rejected', reason || 'Отклонено');
      onRefresh();
    }
  };

  const handleExport = () => {
    const json = exportDatabaseJson();
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `cgc_tournament_${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleImport = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (evt) => {
      const content = evt.target?.result as string;
      if (content && importDatabaseJson(content)) {
        alert('База данных успешно импортирована!');
        onRefresh();
      } else {
        alert('Ошибка при импорте. Проверьте валидность JSON.');
      }
    };
    reader.readAsText(file);
  };

  const handleReset = () => {
    if (confirm('Сбросить данные к начальным демонстрационным значениям?')) {
      resetStoredData();
      onRefresh();
    }
  };

  return (
    <div className="space-y-6">
      {/* Top Banner */}
      <div className="flex flex-col lg:flex-row items-start lg:items-center justify-between gap-4 bg-slate-900/60 p-5 rounded-2xl border border-slate-800">
        <div>
          <div className="flex items-center gap-2">
            <div className="p-2 rounded-xl bg-purple-500/10 text-purple-400 border border-purple-500/20">
              <LayoutDashboard className="w-5 h-5" />
            </div>
            <h2 className="text-xl font-black text-white">Панель главного судьи</h2>
          </div>
          <p className="text-xs text-slate-400 mt-1 max-w-xl">
            Управление текущим ивентом, смена фаз (регистрация / игра / финал), подтверждение заявок команд и сохранение бэкапов.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2 shrink-0">
          <button
            onClick={handleExport}
            className="flex items-center gap-1.5 px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 hover:border-slate-700 text-xs font-semibold text-slate-300 hover:text-white transition-colors"
            title="Выгрузить базу в JSON"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Экспорт JSON</span>
          </button>

          <label className="flex items-center gap-1.5 px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 hover:border-slate-700 text-xs font-semibold text-slate-300 hover:text-white transition-colors cursor-pointer">
            <Upload className="w-3.5 h-3.5" />
            <span>Импорт JSON</span>
            <input type="file" accept=".json" onChange={handleImport} className="hidden" />
          </label>

          <button
            onClick={handleReset}
            className="p-2 rounded-xl bg-slate-950 border border-slate-800 hover:border-rose-900 text-slate-400 hover:text-rose-400 transition-colors"
            title="Сбросить к дефолту"
          >
            <RotateCcw className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {/* Grid: Event Settings & Pending Applications Queue */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left 1: Event Configuration Form */}
        <div className="lg:col-span-1 rounded-2xl bg-slate-900/80 border border-slate-800 p-5 space-y-4">
          <h3 className="text-sm font-black text-white uppercase tracking-wider flex items-center gap-2">
            <Settings className="w-4 h-4 text-amber-400" />
            <span>Настройки текущего ивента</span>
          </h3>

          <form onSubmit={handleSaveEvent} className="space-y-3.5 text-xs">
            {savedNotice && (
              <div className="p-2 rounded-lg bg-emerald-500/20 text-emerald-300 border border-emerald-500/30 font-semibold">
                ✓ Настройки ивента успешно сохранены!
              </div>
            )}

            <div>
              <label className="block text-slate-400 font-semibold mb-1">Название турнира</label>
              <input
                type="text"
                required
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white focus:outline-none focus:border-amber-500"
              />
            </div>

            <div>
              <label className="block text-slate-400 font-semibold mb-1">Статус ивента</label>
              <select
                value={status}
                onChange={(e) => setStatus(e.target.value as any)}
                className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white focus:outline-none focus:border-amber-500"
              >
                <option value="registration_open">🟢 Регистрация открыта</option>
                <option value="in_progress">⚔️ Матчи в процессе (Live)</option>
                <option value="completed">🏆 Ивент завершен</option>
              </select>
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="block text-slate-400 font-semibold mb-1">Макс. слотов</label>
                <input
                  type="number"
                  min={2}
                  max={64}
                  value={maxSlots}
                  onChange={(e) => setMaxSlots(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white focus:outline-none focus:border-amber-500"
                />
              </div>

              <div>
                <label className="block text-slate-400 font-semibold mb-1">Призовой фонд</label>
                <input
                  type="text"
                  value={prizePool}
                  onChange={(e) => setPrizePool(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white focus:outline-none focus:border-amber-500"
                />
              </div>
            </div>

            <div>
              <label className="block text-slate-400 font-semibold mb-1">Правила и регламент</label>
              <textarea
                rows={4}
                value={rules}
                onChange={(e) => setRules(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white focus:outline-none focus:border-amber-500 leading-relaxed"
              />
            </div>

            <button
              type="submit"
              className="w-full py-2.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 font-bold uppercase tracking-wider transition-colors"
            >
              Сохранить параметры
            </button>
          </form>
        </div>

        {/* Right 2: Pending Applications Queue */}
        <div className="lg:col-span-2 rounded-2xl bg-slate-900/80 border border-slate-800 p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-black text-white uppercase tracking-wider flex items-center gap-2">
              <Users className="w-4 h-4 text-purple-400" />
              <span>Очередь заявок команд на проверку ({pendingTeams.length})</span>
            </h3>
            <span className="text-xs text-slate-400">
              Свободно слотов: {Math.max(0, event.maxSlots - approvedTeams.length)}
            </span>
          </div>

          {pendingTeams.length === 0 ? (
            <div className="py-12 text-center rounded-xl bg-slate-950/60 border border-slate-800/80 text-slate-500 text-xs">
              Все поступившие заявки команд проверены! Новых заявок в очереди нет.
            </div>
          ) : (
            <div className="space-y-3">
              {pendingTeams.map((team) => (
                <div
                  key={team.id}
                  className="p-4 rounded-xl bg-slate-950 border border-slate-800 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 text-xs"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-amber-300 font-mono">[{team.tag}]</span>
                      <span className="font-bold text-white text-sm">{team.teamName}</span>
                    </div>
                    <div className="text-slate-400 mt-1">
                      Капитан: <strong className="text-amber-200 font-mono">{team.captainNickname}</strong> ({team.captainDiscord})
                    </div>
                    <div className="text-slate-500 mt-0.5">
                      Состав: {team.members.join(', ')} {team.substitutes.length > 0 && `(Запасные: ${team.substitutes.join(', ')})`}
                    </div>
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      onClick={() => handleApprove(team.id)}
                      className="px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-white font-bold flex items-center gap-1 shadow-sm"
                    >
                      <Check className="w-3.5 h-3.5" />
                      <span>Одобрить слот</span>
                    </button>
                    <button
                      onClick={() => handleReject(team.id)}
                      className="px-3 py-1.5 rounded-lg bg-rose-600/20 hover:bg-rose-600/30 text-rose-300 border border-rose-500/30 font-semibold flex items-center gap-1"
                    >
                      <X className="w-3.5 h-3.5" />
                      <span>Отклонить</span>
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
