'use client';

import React from 'react';
import { Trophy, ShieldAlert, Clock, LayoutDashboard, Sparkles, ShieldCheck, Users, Film } from 'lucide-react';

interface NavbarProps {
  activeTab: 'teams' | 'matches' | 'bans' | 'timeouts' | 'admin';
  setActiveTab: (tab: 'teams' | 'matches' | 'bans' | 'timeouts' | 'admin') => void;
  isAdmin: boolean;
  setIsAdmin: (val: boolean) => void;
  pendingCount: number;
}

export const Navbar: React.FC<NavbarProps> = ({
  activeTab,
  setActiveTab,
  isAdmin,
  setIsAdmin,
  pendingCount,
}) => {
  return (
    <header className="sticky top-0 z-50 backdrop-blur-xl bg-slate-950/80 border-b border-slate-800/80">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16">
          {/* Brand */}
          <div className="flex items-center space-x-3 cursor-pointer" onClick={() => setActiveTab('teams')}>
            <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-amber-500 via-rose-600 to-purple-600 p-0.5 shadow-lg shadow-rose-950/40">
              <div className="w-full h-full bg-slate-950 rounded-[10px] flex items-center justify-center">
                <Trophy className="w-5 h-5 text-amber-400" />
              </div>
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="font-black tracking-wider text-transparent bg-clip-text bg-gradient-to-r from-amber-300 via-rose-400 to-indigo-300 text-lg uppercase">
                  CGC Arena
                </span>
                <span className="px-1.5 py-0.5 rounded text-[10px] font-bold uppercase bg-amber-500/10 text-amber-400 border border-amber-500/20">
                  Активный ивент
                </span>
              </div>
              <p className="text-[11px] text-slate-400 font-mono">Hunger Games Competitive Core</p>
            </div>
          </div>

          {/* Desktop Navigation Links */}
          <nav className="hidden md:flex items-center space-x-1">
            <button
              onClick={() => setActiveTab('teams')}
              className={`flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                activeTab === 'teams'
                  ? 'bg-amber-500/15 text-amber-400 border border-amber-500/30 shadow-sm'
                  : 'text-slate-300 hover:text-white hover:bg-slate-900/60'
              }`}
            >
              <Users className="w-4 h-4" />
              <span>Команды и составы</span>
            </button>

            <button
              onClick={() => setActiveTab('matches')}
              className={`flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                activeTab === 'matches'
                  ? 'bg-purple-500/15 text-purple-300 border border-purple-500/30 shadow-sm'
                  : 'text-slate-300 hover:text-white hover:bg-slate-900/60'
              }`}
            >
              <Film className="w-4 h-4" />
              <span>История матчей</span>
            </button>

            <button
              onClick={() => setActiveTab('bans')}
              className={`flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                activeTab === 'bans'
                  ? 'bg-rose-500/15 text-rose-400 border border-rose-500/30 shadow-sm'
                  : 'text-slate-300 hover:text-white hover:bg-slate-900/60'
              }`}
            >
              <ShieldAlert className="w-4 h-4" />
              <span>Бан-лист</span>
            </button>

            <button
              onClick={() => setActiveTab('timeouts')}
              className={`flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                activeTab === 'timeouts'
                  ? 'bg-blue-500/15 text-blue-400 border border-blue-500/30 shadow-sm'
                  : 'text-slate-300 hover:text-white hover:bg-slate-900/60'
              }`}
            >
              <Clock className="w-4 h-4" />
              <span>Ограниченные (Timeouts)</span>
            </button>

            <button
              onClick={() => setActiveTab('admin')}
              className={`relative flex items-center gap-2 px-3.5 py-2 rounded-lg text-sm font-medium transition-all ${
                activeTab === 'admin'
                  ? 'bg-slate-800 text-white border border-slate-700 shadow-sm'
                  : 'text-slate-300 hover:text-white hover:bg-slate-900/60'
              }`}
            >
              <LayoutDashboard className="w-4 h-4 text-purple-400" />
              <span>Судейство</span>
              {pendingCount > 0 && (
                <span className="ml-1 px-1.5 py-0.2 rounded-full text-[10px] font-bold bg-amber-500 text-slate-950 animate-pulse">
                  {pendingCount}
                </span>
              )}
            </button>
          </nav>

          {/* Admin Toggle */}
          <div className="flex items-center gap-3">
            <button
              onClick={() => setIsAdmin(!isAdmin)}
              className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold border transition-all ${
                isAdmin
                  ? 'bg-purple-900/40 border-purple-500/50 text-purple-300 shadow-md shadow-purple-950/50'
                  : 'bg-slate-900/70 border-slate-800 text-slate-400 hover:text-slate-200'
              }`}
            >
              {isAdmin ? (
                <>
                  <ShieldCheck className="w-3.5 h-3.5 text-purple-400" />
                  <span>Режим судьи: ВКЛ</span>
                </>
              ) : (
                <>
                  <Sparkles className="w-3.5 h-3.5 text-slate-500" />
                  <span>Режим гостя</span>
                </>
              )}
            </button>
          </div>
        </div>

        {/* Mobile Navigation */}
        <div className="md:hidden flex items-center justify-around py-2 border-t border-slate-800/60 text-xs">
          <button
            onClick={() => setActiveTab('teams')}
            className={`py-1.5 px-2 rounded font-medium flex flex-col items-center ${
              activeTab === 'teams' ? 'text-amber-400' : 'text-slate-400'
            }`}
          >
            <Users className="w-4 h-4 mb-0.5" />
            <span>Команды</span>
          </button>
          <button
            onClick={() => setActiveTab('matches')}
            className={`py-1.5 px-2 rounded font-medium flex flex-col items-center ${
              activeTab === 'matches' ? 'text-purple-400' : 'text-slate-400'
            }`}
          >
            <Film className="w-4 h-4 mb-0.5" />
            <span>Матчи</span>
          </button>
          <button
            onClick={() => setActiveTab('bans')}
            className={`py-1.5 px-2 rounded font-medium flex flex-col items-center ${
              activeTab === 'bans' ? 'text-rose-400' : 'text-slate-400'
            }`}
          >
            <ShieldAlert className="w-4 h-4 mb-0.5" />
            <span>Баны</span>
          </button>
          <button
            onClick={() => setActiveTab('timeouts')}
            className={`py-1.5 px-2 rounded font-medium flex flex-col items-center ${
              activeTab === 'timeouts' ? 'text-blue-400' : 'text-slate-400'
            }`}
          >
            <Clock className="w-4 h-4 mb-0.5" />
            <span>Таймауты</span>
          </button>
          <button
            onClick={() => setActiveTab('admin')}
            className={`py-1.5 px-2 rounded font-medium flex flex-col items-center relative ${
              activeTab === 'admin' ? 'text-purple-400' : 'text-slate-400'
            }`}
          >
            <LayoutDashboard className="w-4 h-4 mb-0.5" />
            <span>Панель</span>
            {pendingCount > 0 && (
              <span className="absolute top-0 right-1 w-2 h-2 rounded-full bg-amber-400"></span>
            )}
          </button>
        </div>
      </div>
    </header>
  );
};
