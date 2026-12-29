'use client';

import React from 'react';
import { Users, FileText, Film, ShieldAlert, Clock, CheckCircle2, Trophy } from 'lucide-react';

interface StatsBarProps {
  approvedCount: number;
  maxSlots: number;
  totalApplications: number;
  pendingCount: number;
  matchesPlayed: number;
  activeBans: number;
  activeTimeouts: number;
  onOpenTeams?: () => void;
  onOpenMatches?: () => void;
  onOpenBans?: () => void;
  onOpenTimeouts?: () => void;
}

export const StatsBar: React.FC<StatsBarProps> = ({
  approvedCount,
  maxSlots,
  totalApplications,
  pendingCount,
  matchesPlayed,
  activeBans,
  activeTimeouts,
  onOpenTeams,
  onOpenMatches,
  onOpenBans,
  onOpenTimeouts,
}) => {
  const percentFilled = Math.min(100, Math.round((approvedCount / maxSlots) * 100));

  return (
    <div className="grid grid-cols-2 md:grid-cols-4 gap-3 sm:gap-4 mb-8">
      {/* 1. Event Slots & Teams */}
      <div
        onClick={onOpenTeams}
        className="relative overflow-hidden rounded-xl bg-gradient-to-br from-slate-900/90 to-slate-900/40 p-4 border border-amber-500/20 shadow-md hover:border-amber-500/40 transition-colors cursor-pointer group"
      >
        <div className="flex items-center justify-between mb-2">
          <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider group-hover:text-amber-300 transition-colors">
            Слоты команд
          </span>
          <div className="p-2 rounded-lg bg-amber-500/10 text-amber-400">
            <Users className="w-4 h-4" />
          </div>
        </div>
        <div className="flex items-baseline gap-2">
          <span className="text-2xl sm:text-3xl font-black text-white">{approvedCount}</span>
          <span className="text-xs text-amber-400 font-medium">/ {maxSlots} команд</span>
        </div>
        <div className="w-full h-1.5 rounded-full bg-slate-950 mt-2 overflow-hidden">
          <div
            className="h-full bg-gradient-to-r from-amber-500 to-rose-500 rounded-full"
            style={{ width: `${percentFilled}%` }}
          />
        </div>
        <p className="text-[11px] text-slate-500 mt-1.5">
          {pendingCount > 0 ? (
            <span className="text-amber-400 font-medium">{pendingCount} заявки на проверке</span>
          ) : (
            `Свободно: ${Math.max(0, maxSlots - approvedCount)} слотов`
          )}
        </p>
      </div>

      {/* 2. Matches Played */}
      <div
        onClick={onOpenMatches}
        className="relative overflow-hidden rounded-xl bg-gradient-to-br from-slate-900/90 to-slate-900/40 p-4 border border-purple-500/20 shadow-md hover:border-purple-500/40 transition-colors cursor-pointer group"
      >
        <div className="flex items-center justify-between mb-2">
          <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider group-hover:text-purple-300 transition-colors">
            История матчей
          </span>
          <div className="p-2 rounded-lg bg-purple-500/10 text-purple-400">
            <Film className="w-4 h-4" />
          </div>
        </div>
        <div className="flex items-baseline gap-2">
          <span className="text-2xl sm:text-3xl font-black text-white">{matchesPlayed}</span>
          <span className="text-xs text-purple-300 font-medium">раундов</span>
        </div>
        <p className="text-[11px] text-slate-500 mt-2">
          Серверные реплеи CGC доступны к просмотру
        </p>
      </div>

      {/* 3. Permanent Bans */}
      <div
        onClick={onOpenBans}
        className="relative overflow-hidden rounded-xl bg-gradient-to-br from-slate-900/90 to-slate-900/40 p-4 border border-rose-500/20 shadow-md hover:border-rose-500/40 transition-colors cursor-pointer group"
      >
        <div className="flex items-center justify-between mb-2">
          <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider group-hover:text-rose-300 transition-colors">
            Бан-лист (Перманент)
          </span>
          <div className="p-2 rounded-lg bg-rose-500/10 text-rose-400">
            <ShieldAlert className="w-4 h-4" />
          </div>
        </div>
        <div className="flex items-baseline gap-2">
          <span className="text-2xl sm:text-3xl font-black text-rose-400">{activeBans}</span>
          <span className="text-xs text-slate-400">нарушителей</span>
        </div>
        <p className="text-[11px] text-slate-500 mt-2">Автоматический блок заявок</p>
      </div>

      {/* 4. Timeouts */}
      <div
        onClick={onOpenTimeouts}
        className="relative overflow-hidden rounded-xl bg-gradient-to-br from-slate-900/90 to-slate-900/40 p-4 border border-blue-500/20 shadow-md hover:border-blue-500/40 transition-colors cursor-pointer group"
      >
        <div className="flex items-center justify-between mb-2">
          <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider group-hover:text-blue-300 transition-colors">
            Лист ограничений
          </span>
          <div className="p-2 rounded-lg bg-blue-500/10 text-blue-400">
            <Clock className="w-4 h-4" />
          </div>
        </div>
        <div className="flex items-baseline gap-2">
          <span className="text-2xl sm:text-3xl font-black text-blue-400">{activeTimeouts}</span>
          <span className="text-xs text-slate-400">под таймаутом</span>
        </div>
        <p className="text-[11px] text-slate-500 mt-2">Кулдаун с автоснятием</p>
      </div>
    </div>
  );
};
