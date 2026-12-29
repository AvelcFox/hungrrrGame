'use client';

import React, { useState, useEffect, useCallback } from 'react';
import { Navbar } from '@/components/Navbar';
import { StatsBar } from '@/components/StatsBar';
import { TeamsRosterView } from '@/components/TeamsRosterView';
import { MatchHistoryView } from '@/components/MatchHistoryView';
import { RegisterTeamModal } from '@/components/RegisterTeamModal';
import { BanListTable } from '@/components/BanListTable';
import { TimeoutListTable } from '@/components/TimeoutListTable';
import { AdminPanel } from '@/components/AdminPanel';
import { Trophy, Swords, ShieldAlert, Sparkles, Flame, Calendar, Users, Film, Clock } from 'lucide-react';
import { CurrentEvent, TeamRoster, MatchRecord, BanRecord, TimeoutRecord } from '@/lib/types';
import { getStoredData, INITIAL_EVENT_DATA } from '@/lib/tournamentService';

export default function HomePage() {
  const [activeTab, setActiveTab] = useState<'teams' | 'matches' | 'bans' | 'timeouts' | 'admin'>('teams');
  const [isAdmin, setIsAdmin] = useState(false);

  // Data states
  const [event, setEvent] = useState<CurrentEvent>(INITIAL_EVENT_DATA.event);
  const [teams, setTeams] = useState<TeamRoster[]>(INITIAL_EVENT_DATA.teams);
  const [matches, setMatches] = useState<MatchRecord[]>(INITIAL_EVENT_DATA.matches);
  const [bans, setBans] = useState<BanRecord[]>(INITIAL_EVENT_DATA.bans);
  const [timeouts, setTimeouts] = useState<TimeoutRecord[]>(INITIAL_EVENT_DATA.timeouts);

  // Modal State
  const [isRegisterOpen, setIsRegisterOpen] = useState(false);
  const [teamToEdit, setTeamToEdit] = useState<TeamRoster | null>(null);

  const fetchData = useCallback(() => {
    try {
      const db = getStoredData();
      setEvent(db.event);
      setTeams(db.teams);
      setMatches(db.matches);
      setBans(db.bans);
      setTimeouts(db.timeouts);
    } catch (err) {
      console.error('Failed to load portal data', err);
    }
  }, []);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  const handleOpenRegister = (team?: TeamRoster) => {
    setTeamToEdit(team || null);
    setIsRegisterOpen(true);
  };

  const approvedTeams = teams.filter((t) => t.status === 'approved');
  const pendingTeams = teams.filter((t) => t.status === 'pending');
  const now = Date.now();
  const activeBansCount = bans.filter((b) => b.active).length;
  const activeTimeoutsCount = timeouts.filter((t) => t.active && new Date(t.expiresAt).getTime() > now).length;

  const statusConfig = {
    registration_open: {
      label: 'Регистрация открыта',
      bg: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30',
      dot: 'bg-emerald-400 animate-pulse',
    },
    in_progress: {
      label: 'Матчи в процессе (Live)',
      bg: 'bg-amber-500/15 text-amber-300 border-amber-500/40',
      dot: 'bg-amber-400 animate-ping',
    },
    completed: {
      label: 'Ивент завершен',
      bg: 'bg-slate-800 text-slate-400 border-slate-700',
      dot: 'bg-slate-500',
    },
  };

  const currentStatus = statusConfig[event.status];

  return (
    <div className="min-h-screen flex flex-col bg-[#050814] text-slate-100">
      {/* Navigation */}
      <Navbar
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        isAdmin={isAdmin}
        setIsAdmin={setIsAdmin}
        pendingCount={pendingTeams.length}
      />

      {/* Hero: Single Active Event Focus */}
      <section className="relative overflow-hidden border-b border-slate-800/80 bg-gradient-to-b from-slate-950 via-slate-900/60 to-[#050814] pt-8 pb-10">
        <div className="absolute top-0 left-1/2 -translate-x-1/2 w-3/4 max-w-5xl h-48 bg-gradient-to-r from-amber-500/10 via-rose-500/15 to-purple-600/10 blur-3xl pointer-events-none rounded-full" />

        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 relative z-10">
          <div className="flex flex-col lg:flex-row items-start lg:items-center justify-between gap-6">
            <div className="max-w-2xl">
              {/* Event Status & Badges */}
              <div className="flex items-center gap-2 mb-3 flex-wrap">
                <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-amber-500/10 border border-amber-500/20 text-amber-300 text-xs font-semibold">
                  <Flame className="w-3.5 h-3.5 text-amber-400" />
                  <span>Единый активный ивент</span>
                </span>

                <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold border ${currentStatus.bg}`}>
                  <span className={`w-2 h-2 rounded-full ${currentStatus.dot}`} />
                  <span>{currentStatus.label}</span>
                </span>

                <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-slate-800/80 text-slate-300 border border-slate-700 text-xs font-mono">
                  Формат: {event.teamSize}x{event.teamSize} (Сквады)
                </span>
              </div>

              {/* Title & Subtitle */}
              <h1 className="text-3xl sm:text-4xl lg:text-5xl font-black tracking-tight text-white uppercase">
                {event.title}
              </h1>
              <p className="mt-2 text-sm sm:text-base text-slate-400 leading-relaxed">
                {event.rules}
              </p>

              {/* Meta info tags */}
              <div className="flex flex-wrap items-center gap-4 mt-4 text-xs font-medium text-slate-300">
                <div className="flex items-center gap-1.5 bg-slate-900/80 px-3 py-1.5 rounded-xl border border-slate-800">
                  <Trophy className="w-4 h-4 text-amber-400" />
                  <span>Призовой фонд: <strong className="text-amber-300">{event.prizePool}</strong></span>
                </div>

                <div className="flex items-center gap-1.5 bg-slate-900/80 px-3 py-1.5 rounded-xl border border-slate-800">
                  <Calendar className="w-4 h-4 text-rose-400" />
                  <span>Старт: <strong>{new Date(event.startDate).toLocaleDateString('ru-RU', { day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit' })}</strong></span>
                </div>

                <div className="flex items-center gap-1.5 bg-slate-900/80 px-3 py-1.5 rounded-xl border border-slate-800">
                  <Users className="w-4 h-4 text-indigo-400" />
                  <span>Слоты: <strong className="text-white">{approvedTeams.length} / {event.maxSlots}</strong></span>
                </div>
              </div>
            </div>

            {/* Quick Actions */}
            <div className="flex flex-col sm:flex-row lg:flex-col gap-2.5 w-full sm:w-auto shrink-0">
              {event.status === 'registration_open' && (
                <button
                  onClick={() => handleOpenRegister()}
                  disabled={approvedTeams.length >= event.maxSlots}
                  className={`px-6 py-3 rounded-xl font-bold text-xs uppercase tracking-wider flex items-center justify-center gap-2 transition-all shadow-xl ${
                    approvedTeams.length >= event.maxSlots
                      ? 'bg-slate-800 text-slate-500 cursor-not-allowed'
                      : 'bg-gradient-to-r from-amber-500 to-rose-600 hover:from-amber-400 hover:to-rose-500 text-slate-950 shadow-rose-950/40'
                  }`}
                >
                  <Swords className="w-4 h-4" />
                  <span>{approvedTeams.length >= event.maxSlots ? 'Все слоты заняты' : 'Заявить состав команды'}</span>
                </button>
              )}

              <button
                onClick={() => setActiveTab('matches')}
                className="px-6 py-3 rounded-xl bg-slate-900 hover:bg-slate-800 text-slate-200 border border-slate-800 font-semibold text-xs flex items-center justify-center gap-2 transition-colors"
              >
                <Film className="w-4 h-4 text-purple-400" />
                <span>История матчей ({matches.length})</span>
              </button>

              <button
                onClick={() => setActiveTab('bans')}
                className="px-6 py-2 rounded-xl bg-slate-950 hover:bg-slate-900 text-rose-400 border border-rose-500/30 text-xs flex items-center justify-center gap-2 transition-colors"
              >
                <ShieldAlert className="w-3.5 h-3.5" />
                <span>Реестр банов ({activeBansCount})</span>
              </button>
            </div>
          </div>
        </div>
      </section>

      {/* Main Container */}
      <main className="flex-1 max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 w-full">
        {/* Stats bar */}
        <StatsBar
          approvedCount={approvedTeams.length}
          maxSlots={event.maxSlots}
          totalApplications={teams.length}
          pendingCount={pendingTeams.length}
          matchesPlayed={matches.length}
          activeBans={activeBansCount}
          activeTimeouts={activeTimeoutsCount}
          onOpenTeams={() => setActiveTab('teams')}
          onOpenMatches={() => setActiveTab('matches')}
          onOpenBans={() => setActiveTab('bans')}
          onOpenTimeouts={() => setActiveTab('timeouts')}
        />

        {/* Tab 1: Teams & Rosters (Key focus) */}
        {activeTab === 'teams' && (
          <TeamsRosterView
            event={event}
            teams={teams}
            isAdmin={isAdmin}
            onOpenRegister={handleOpenRegister}
            onRefresh={fetchData}
          />
        )}

        {/* Tab 2: Match History */}
        {activeTab === 'matches' && (
          <MatchHistoryView
            matches={matches}
            teams={teams}
            isAdmin={isAdmin}
            onRefresh={fetchData}
          />
        )}

        {/* Tab 3: Ban List */}
        {activeTab === 'bans' && (
          <BanListTable bans={bans} isAdmin={isAdmin} onRefresh={fetchData} />
        )}

        {/* Tab 4: Timeouts */}
        {activeTab === 'timeouts' && (
          <TimeoutListTable
            timeouts={timeouts}
            isAdmin={isAdmin}
            onRefresh={fetchData}
          />
        )}

        {/* Tab 5: Admin Panel */}
        {activeTab === 'admin' && (
          <AdminPanel
            event={event}
            teams={teams}
            onRefresh={fetchData}
          />
        )}
      </main>

      {/* Register/Edit Team Modal */}
      <RegisterTeamModal
        event={event}
        teamToEdit={teamToEdit}
        isOpen={isRegisterOpen}
        onClose={() => setIsRegisterOpen(false)}
        onSuccess={fetchData}
      />

      {/* Footer */}
      <footer className="mt-auto border-t border-slate-900 bg-slate-950/80 py-8 text-xs text-slate-500">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-center justify-between gap-4">
          <div className="flex items-center gap-2">
            <Trophy className="w-4 h-4 text-amber-500" />
            <span className="font-bold text-slate-300">CGC Tournament Arena</span>
            <span>— Соревновательный регламент Minecraft Hunger Games Core</span>
          </div>
          <div className="flex items-center gap-4 text-[11px]">
            <span>Cloudflare Pages Static Export</span>
            <span>Replay Module: Fabric 1.21.x</span>
            <span>v2.0.0</span>
          </div>
        </div>
      </footer>
    </div>
  );
}
