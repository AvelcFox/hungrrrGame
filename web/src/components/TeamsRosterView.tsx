'use client';

import React, { useState } from 'react';
import { Users, Shield, Trophy, Swords, Search, Plus, Edit2, CheckCircle2, Clock, AlertTriangle, Trash2, Award } from 'lucide-react';
import { TeamRoster, CurrentEvent } from '@/lib/types';
import { setTeamStatus, deleteTeam } from '@/lib/tournamentService';

interface TeamsRosterViewProps {
  event: CurrentEvent;
  teams: TeamRoster[];
  isAdmin: boolean;
  onOpenRegister: (teamToEdit?: TeamRoster) => void;
  onRefresh: () => void;
}

export const TeamsRosterView: React.FC<TeamsRosterViewProps> = ({
  event,
  teams,
  isAdmin,
  onOpenRegister,
  onRefresh,
}) => {
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<'all' | 'approved' | 'pending' | 'leaderboard'>('all');

  const approvedTeams = teams.filter((t) => t.status === 'approved');
  const pendingTeams = teams.filter((t) => t.status === 'pending');

  let displayTeams = [...teams];

  if (filter === 'approved') {
    displayTeams = displayTeams.filter((t) => t.status === 'approved');
  } else if (filter === 'pending') {
    displayTeams = displayTeams.filter((t) => t.status === 'pending');
  } else if (filter === 'leaderboard') {
    displayTeams = displayTeams
      .filter((t) => t.status === 'approved')
      .sort((a, b) => b.score - a.score || b.kills - a.kills);
  }

  if (search.trim()) {
    const q = search.toLowerCase();
    displayTeams = displayTeams.filter(
      (t) =>
        t.teamName.toLowerCase().includes(q) ||
        t.tag.toLowerCase().includes(q) ||
        t.captainNickname.toLowerCase().includes(q) ||
        t.members.some((m) => m.toLowerCase().includes(q)) ||
        t.substitutes.some((s) => s.toLowerCase().includes(q))
    );
  }

  const handleApprove = (id: string) => {
    setTeamStatus(id, 'approved');
    onRefresh();
  };

  const handleReject = (id: string) => {
    const reason = prompt('Причина отклонения команды:');
    if (reason !== null) {
      setTeamStatus(id, 'rejected', reason || 'Отклонено судейской коллегией');
      onRefresh();
    }
  };

  const handleDelete = (id: string) => {
    if (confirm('Удалить команду из списка участников?')) {
      deleteTeam(id);
      onRefresh();
    }
  };

  return (
    <div className="space-y-6">
      {/* Event Slots Overview Bar */}
      <div className="p-5 rounded-2xl bg-slate-900/70 border border-slate-800 shadow-xl flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <div className="p-2 rounded-xl bg-amber-500/10 text-amber-400 border border-amber-500/20">
              <Users className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-xl font-black text-white flex items-center gap-2">
                <span>Составы команд и участники</span>
                <span className="text-xs font-mono font-semibold px-2 py-0.5 rounded-full bg-slate-800 text-slate-300">
                  {approvedTeams.length} / {event.maxSlots} слотов
                </span>
              </h2>
              <p className="text-xs text-slate-400 mt-0.5">
                Формат: <strong>{event.format.toUpperCase()} ({event.teamSize} игрока в основном составе)</strong>. Ниже представлен подробный ростер каждого коллектива.
              </p>
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5 w-full md:w-auto">
          {event.status === 'registration_open' && (
            <button
              onClick={() => onOpenRegister()}
              disabled={approvedTeams.length >= event.maxSlots}
              className={`px-4 py-2.5 rounded-xl font-bold text-xs uppercase tracking-wider flex items-center gap-2 transition-all shadow-lg ${
                approvedTeams.length >= event.maxSlots
                  ? 'bg-slate-800 text-slate-500 cursor-not-allowed'
                  : 'bg-gradient-to-r from-amber-500 to-rose-600 hover:from-amber-400 hover:to-rose-500 text-slate-950 shadow-rose-950/40'
              }`}
            >
              <Plus className="w-4 h-4" />
              <span>{approvedTeams.length >= event.maxSlots ? 'Слоты набраны' : 'Заявить команду'}</span>
            </button>
          )}
        </div>
      </div>

      {/* Filter toolbar */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Поиск по названию команды, тегу или нику игрока..."
            className="w-full pl-10 pr-4 py-2 rounded-xl bg-slate-900 border border-slate-800 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-amber-500"
          />
        </div>

        <div className="flex items-center gap-1 p-1 rounded-xl bg-slate-900 border border-slate-800 self-start sm:self-auto text-xs overflow-x-auto">
          <button
            onClick={() => setFilter('all')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all whitespace-nowrap ${
              filter === 'all'
                ? 'bg-amber-500/20 text-amber-400 border border-amber-500/30'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            Все команды ({teams.length})
          </button>
          <button
            onClick={() => setFilter('approved')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all whitespace-nowrap ${
              filter === 'approved'
                ? 'bg-emerald-500/20 text-emerald-400 border border-emerald-500/30'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            Одобрено в сетку ({approvedTeams.length})
          </button>
          <button
            onClick={() => setFilter('pending')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all whitespace-nowrap ${
              filter === 'pending'
                ? 'bg-blue-500/20 text-blue-400 border border-blue-500/30'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            На рассмотрении ({pendingTeams.length})
          </button>
          <button
            onClick={() => setFilter('leaderboard')}
            className={`px-3 py-1.5 rounded-lg font-semibold transition-all whitespace-nowrap flex items-center gap-1 ${
              filter === 'leaderboard'
                ? 'bg-purple-500/20 text-purple-300 border border-purple-500/30'
                : 'text-slate-400 hover:text-white'
            }`}
          >
            <Trophy className="w-3 h-3 text-amber-400" />
            <span>Рейтинг турнира</span>
          </button>
        </div>
      </div>

      {/* Teams Grid */}
      {displayTeams.length === 0 ? (
        <div className="py-16 text-center rounded-2xl border border-slate-800 bg-slate-900/40 text-slate-400 text-xs">
          Команд по выбранному фильтру не найдено.
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {displayTeams.map((team, idx) => (
            <div
              key={team.id}
              className="rounded-2xl bg-slate-900/80 border border-slate-800 hover:border-slate-700/80 transition-all p-5 shadow-xl flex flex-col justify-between space-y-4 group relative overflow-hidden"
            >
              {/* Card Header: Tag, Name, Status, Score */}
              <div>
                <div className="flex items-start justify-between gap-3 mb-3">
                  <div className="flex items-center gap-3">
                    <div className="w-11 h-11 rounded-xl bg-gradient-to-tr from-slate-950 to-slate-800 border border-slate-700 flex items-center justify-center font-black text-sm tracking-wider text-amber-400 shadow-inner">
                      [{team.tag || 'TEAM'}]
                    </div>
                    <div>
                      <div className="flex items-center gap-2">
                        <h3 className="text-base sm:text-lg font-black text-white group-hover:text-amber-300 transition-colors">
                          {team.teamName}
                        </h3>
                        {team.seed && (
                          <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-slate-800 text-slate-400">
                            Посев #{team.seed}
                          </span>
                        )}
                      </div>
                      <div className="text-[11px] text-slate-400 flex items-center gap-2 mt-0.5">
                        <span>Капитан:</span>
                        <span className="text-amber-300 font-mono font-bold">
                          {team.captainNickname}
                        </span>
                        <span className="text-slate-600">•</span>
                        <span className="text-indigo-300 font-mono text-[10px]">
                          {team.captainDiscord}
                        </span>
                      </div>
                    </div>
                  </div>

                  <div className="flex flex-col items-end gap-1.5 shrink-0">
                    {team.status === 'approved' && (
                      <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-500/10 text-emerald-400 border border-emerald-500/30 flex items-center gap-1">
                        <CheckCircle2 className="w-3 h-3" />
                        <span>Слот подтвержден</span>
                      </span>
                    )}
                    {team.status === 'pending' && (
                      <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-amber-500/10 text-amber-400 border border-amber-500/30 flex items-center gap-1">
                        <Clock className="w-3 h-3" />
                        <span>На проверке</span>
                      </span>
                    )}
                    {team.status === 'rejected' && (
                      <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-rose-500/10 text-rose-400 border border-rose-500/30">
                        Отклонена
                      </span>
                    )}

                    <div className="flex items-center gap-2 text-xs font-mono">
                      <span className="text-amber-400 font-bold flex items-center gap-1">
                        <Award className="w-3 h-3" />
                        <span>{team.score} PTS</span>
                      </span>
                      <span className="text-slate-400 flex items-center gap-1">
                        <Swords className="w-3 h-3 text-rose-400" />
                        <span>{team.kills} K</span>
                      </span>
                    </div>
                  </div>
                </div>

                {/* Main Roster Block */}
                <div className="bg-slate-950/80 rounded-xl p-3.5 border border-slate-800/90 space-y-3">
                  <div>
                    <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider block mb-2">
                      Основной состав ({1 + team.members.length} чел.):
                    </span>
                    <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                      {/* Captain Avatar */}
                      <div className="flex items-center gap-2 p-1.5 rounded-lg bg-amber-500/5 border border-amber-500/20">
                        <img
                          src={`https://mc-heads.net/avatar/${team.captainNickname}/28`}
                          alt={team.captainNickname}
                          className="w-7 h-7 rounded bg-slate-900 border border-slate-700 shrink-0"
                          onError={(e) => {
                            (e.target as HTMLElement).style.display = 'none';
                          }}
                        />
                        <div className="min-w-0">
                          <div className="text-[11px] font-bold font-mono text-amber-300 truncate">
                            {team.captainNickname}
                          </div>
                          <div className="text-[9px] uppercase tracking-wider text-amber-500 font-semibold">
                            Капитан (Лидер)
                          </div>
                        </div>
                      </div>

                      {/* Teammates Avatars */}
                      {team.members.map((member, mIdx) => (
                        <div
                          key={mIdx}
                          className="flex items-center gap-2 p-1.5 rounded-lg bg-slate-900/60 border border-slate-800/80"
                        >
                          <img
                            src={`https://mc-heads.net/avatar/${member}/28`}
                            alt={member}
                            className="w-7 h-7 rounded bg-slate-900 border border-slate-700 shrink-0"
                            onError={(e) => {
                              (e.target as HTMLElement).style.display = 'none';
                            }}
                          />
                          <div className="min-w-0">
                            <div className="text-[11px] font-bold font-mono text-slate-200 truncate">
                              {member}
                            </div>
                            <div className="text-[9px] text-slate-500">
                              Игрок #{mIdx + 2}
                            </div>
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>

                  {/* Substitutes */}
                  {team.substitutes.length > 0 && (
                    <div className="pt-2 border-t border-slate-900 flex items-center gap-2 text-xs">
                      <span className="text-[10px] text-slate-500 font-semibold uppercase">
                        Запасные:
                      </span>
                      <div className="flex flex-wrap gap-1.5">
                        {team.substitutes.map((sub, sIdx) => (
                          <span
                            key={sIdx}
                            className="px-2 py-0.5 rounded bg-slate-900 border border-slate-800 text-[11px] font-mono text-slate-400"
                          >
                            {sub}
                          </span>
                        ))}
                      </div>
                    </div>
                  )}

                  {team.notes && (
                    <p className="text-[11px] text-slate-400 italic pt-1 border-t border-slate-900">
                      &quot;{team.notes}&quot;
                    </p>
                  )}

                  {team.rejectReason && (
                    <div className="p-2 rounded bg-rose-950/40 border border-rose-800/40 text-rose-300 text-[11px]">
                      Причина отклонения: {team.rejectReason}
                    </div>
                  )}
                </div>
              </div>

              {/* Bottom Actions for Admin / Edit */}
              {isAdmin && (
                <div className="flex items-center justify-between pt-2 border-t border-slate-800/80 text-xs">
                  <span className="text-[10px] text-slate-500">
                    Подано:{' '}
                    {new Date(team.submittedAt).toLocaleDateString('ru-RU', {
                      day: 'numeric',
                      month: 'short',
                    })}
                  </span>

                  <div className="flex items-center gap-1.5">
                    {team.status !== 'approved' && (
                      <button
                        onClick={() => handleApprove(team.id)}
                        className="px-2.5 py-1 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-white font-bold text-xs"
                      >
                        Одобрить слот
                      </button>
                    )}
                    {team.status !== 'rejected' && (
                      <button
                        onClick={() => handleReject(team.id)}
                        className="px-2.5 py-1 rounded-lg bg-rose-600/20 hover:bg-rose-600/30 text-rose-300 border border-rose-500/30 text-xs"
                      >
                        Отклонить
                      </button>
                    )}
                    <button
                      onClick={() => onOpenRegister(team)}
                      className="p-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300"
                      title="Редактировать состав"
                    >
                      <Edit2 className="w-3.5 h-3.5" />
                    </button>
                    <button
                      onClick={() => handleDelete(team.id)}
                      className="p-1.5 rounded-lg bg-slate-800 hover:bg-rose-950 text-slate-400 hover:text-rose-400"
                      title="Удалить"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
