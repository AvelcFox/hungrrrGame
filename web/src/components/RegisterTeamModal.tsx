'use client';

import React, { useState, useEffect } from 'react';
import { X, Users, ShieldAlert, CheckCircle2, Swords, AlertTriangle, Send } from 'lucide-react';
import { TeamRoster, CurrentEvent } from '@/lib/types';
import { checkPlayerRestriction, registerOrUpdateTeam } from '@/lib/tournamentService';

interface RegisterTeamModalProps {
  event: CurrentEvent;
  teamToEdit: TeamRoster | null;
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
}

export const RegisterTeamModal: React.FC<RegisterTeamModalProps> = ({
  event,
  teamToEdit,
  isOpen,
  onClose,
  onSuccess,
}) => {
  const [teamName, setTeamName] = useState('');
  const [tag, setTag] = useState('');
  const [captainNickname, setCaptainNickname] = useState('');
  const [captainDiscord, setCaptainDiscord] = useState('');
  const [captainContact, setCaptainContact] = useState('');
  const [members, setMembers] = useState<string[]>([]);
  const [substitutes, setSubstitutes] = useState<string[]>(['']);
  const [notes, setNotes] = useState('');

  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  // Live anti-ban check cache
  const [nickChecks, setNickChecks] = useState<Record<string, { restricted?: boolean; reason?: string; type?: string }>>({});

  useEffect(() => {
    setErrorMessage(null);
    setSuccessMessage(null);

    if (teamToEdit) {
      setTeamName(teamToEdit.teamName);
      setTag(teamToEdit.tag);
      setCaptainNickname(teamToEdit.captainNickname);
      setCaptainDiscord(teamToEdit.captainDiscord);
      setCaptainContact(teamToEdit.captainContact || '');
      setMembers([...teamToEdit.members]);
      setSubstitutes(teamToEdit.substitutes.length > 0 ? [...teamToEdit.substitutes] : ['']);
      setNotes(teamToEdit.notes || '');
    } else {
      setTeamName('');
      setTag('');
      setCaptainNickname('');
      setCaptainDiscord('');
      setCaptainContact('');
      const neededMembers = Math.max(0, event.teamSize - 1);
      setMembers(new Array(neededMembers).fill(''));
      setSubstitutes(['']);
      setNotes('');
    }
  }, [teamToEdit, event, isOpen]);

  const checkNick = (nick: string) => {
    const trimmed = nick.trim();
    if (!trimmed || trimmed.length < 2) return;
    const res = checkPlayerRestriction(trimmed, event.startDate);
    setNickChecks((prev) => ({
      ...prev,
      [trimmed]: { restricted: res.restricted, reason: res.reason, type: res.type },
    }));
  };

  const handleMemberChange = (index: number, val: string) => {
    const updated = [...members];
    updated[index] = val;
    setMembers(updated);
  };

  const handleSubChange = (index: number, val: string) => {
    const updated = [...substitutes];
    updated[index] = val;
    setSubstitutes(updated);
  };

  const addSubstituteField = () => {
    if (substitutes.length < 2) {
      setSubstitutes([...substitutes, '']);
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMessage(null);
    setSuccessMessage(null);
    setLoading(true);

    const cleanMembers = members.filter((m) => m.trim().length > 0);
    const cleanSubs = substitutes.filter((s) => s.trim().length > 0);

    const res = registerOrUpdateTeam({
      id: teamToEdit ? teamToEdit.id : undefined,
      teamName,
      tag: tag || undefined,
      captainNickname,
      captainDiscord,
      captainContact,
      members: cleanMembers,
      substitutes: cleanSubs,
      notes,
    });

    if (!res.success) {
      setErrorMessage(res.error || 'Ошибка при сохранении команды');
      setLoading(false);
      return;
    }

    setSuccessMessage(
      teamToEdit ? 'Состав команды успешно обновлен!' : 'Заявка команды успешно подана судьям!'
    );

    setTimeout(() => {
      onSuccess();
      onClose();
      setLoading(false);
    }, 1200);
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/80 backdrop-blur-sm overflow-y-auto">
      <div className="relative w-full max-w-2xl bg-slate-900 border border-slate-800 rounded-2xl shadow-2xl overflow-hidden my-8">
        {/* Header */}
        <div className="p-5 bg-gradient-to-r from-amber-600 via-rose-700 to-indigo-950 relative flex items-start justify-between">
          <div className="relative z-10 pr-6">
            <span className="text-[11px] font-semibold tracking-wider uppercase text-amber-200">
              {event.title}
            </span>
            <h2 className="text-xl sm:text-2xl font-black text-white mt-0.5">
              {teamToEdit ? 'Редактировать состав команды' : 'Заявить команду на турнир'}
            </h2>
            <p className="text-xs text-white/80 mt-1">
              Формат: <strong>{event.teamSize} игрока в основном составе</strong>. Все ники проверяются по бан-листу.
            </p>
          </div>

          <button
            onClick={onClose}
            className="p-1.5 rounded-lg bg-black/40 hover:bg-black/60 text-white transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="p-5 space-y-4 max-h-[75vh] overflow-y-auto">
          {errorMessage && (
            <div className="p-3 rounded-xl bg-rose-500/10 border border-rose-500/30 text-rose-300 text-xs flex items-start gap-2">
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
              <div>
                <span className="font-bold block">Внимание:</span>
                <span>{errorMessage}</span>
              </div>
            </div>
          )}

          {successMessage && (
            <div className="p-3 rounded-xl bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 text-xs flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 shrink-0" />
              <span>{successMessage}</span>
            </div>
          )}

          {/* Team Name and Tag */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-300 mb-1">
                Название команды <span className="text-rose-400">*</span>
              </label>
              <input
                type="text"
                required
                value={teamName}
                onChange={(e) => setTeamName(e.target.value)}
                placeholder="Например: Shadow Hunters, Iron Vanguard"
                className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-amber-500"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-300 mb-1">
                Тег команды
              </label>
              <input
                type="text"
                maxLength={5}
                value={tag}
                onChange={(e) => setTag(e.target.value.toUpperCase())}
                placeholder="SHDW"
                className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-amber-300 font-mono font-bold uppercase focus:outline-none focus:border-amber-500"
              />
            </div>
          </div>

          {/* Captain and Discord */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-300 mb-1">
                Ник капитана (Minecraft) <span className="text-rose-400">*</span>
              </label>
              <div className="relative">
                <input
                  type="text"
                  required
                  value={captainNickname}
                  onChange={(e) => {
                    setCaptainNickname(e.target.value);
                    checkNick(e.target.value);
                  }}
                  placeholder="Точный никнейм капитана"
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white font-mono focus:outline-none focus:border-amber-500"
                />
                {nickChecks[captainNickname]?.restricted && (
                  <span className="absolute right-2 top-2 text-rose-400 text-[10px] font-bold flex items-center gap-1">
                    <ShieldAlert className="w-3.5 h-3.5" /> В бане!
                  </span>
                )}
              </div>
              {nickChecks[captainNickname]?.restricted && (
                <p className="text-[10px] text-rose-400 mt-1">
                  {nickChecks[captainNickname]?.reason}
                </p>
              )}
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-300 mb-1">
                Discord капитана <span className="text-rose-400">*</span>
              </label>
              <input
                type="text"
                required
                value={captainDiscord}
                onChange={(e) => setCaptainDiscord(e.target.value)}
                placeholder="username#0000 или @username"
                className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-amber-500"
              />
            </div>
          </div>

          {/* Main Roster Players */}
          {members.length > 0 && (
            <div className="p-3.5 rounded-xl bg-slate-950/70 border border-slate-800/80 space-y-2.5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-300 flex items-center gap-1.5">
                  <Users className="w-3.5 h-3.5 text-indigo-400" />
                  <span>Тиммейты (Основной состав — {members.length} чел.)</span>
                </span>
                <span className="text-[10px] text-slate-500">Автопроверка на баны</span>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                {members.map((member, idx) => (
                  <div key={idx}>
                    <div className="relative">
                      <input
                        type="text"
                        required
                        value={member}
                        onChange={(e) => {
                          handleMemberChange(idx, e.target.value);
                          checkNick(e.target.value);
                        }}
                        placeholder={`Ник игрока #${idx + 2}`}
                        className="w-full px-3 py-1.5 rounded-lg bg-slate-900 border border-slate-800 text-xs text-white font-mono focus:outline-none focus:border-indigo-500"
                      />
                      {nickChecks[member]?.restricted && (
                        <span className="absolute right-2 top-2 text-rose-400 text-[10px] font-bold flex items-center gap-1">
                          <ShieldAlert className="w-3.5 h-3.5" /> В бане!
                        </span>
                      )}
                    </div>
                    {nickChecks[member]?.restricted && (
                      <p className="text-[10px] text-rose-400 mt-0.5">
                        {nickChecks[member]?.reason}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Substitutes */}
          <div>
            <div className="flex items-center justify-between mb-1">
              <label className="text-xs font-semibold text-slate-300">
                Запасные игроки (необязательно)
              </label>
              {substitutes.length < 2 && (
                <button
                  type="button"
                  onClick={addSubstituteField}
                  className="text-[11px] text-indigo-400 hover:text-indigo-300"
                >
                  + Добавить запасного
                </button>
              )}
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              {substitutes.map((sub, idx) => (
                <input
                  key={idx}
                  type="text"
                  value={sub}
                  onChange={(e) => {
                    handleSubChange(idx, e.target.value);
                    checkNick(e.target.value);
                  }}
                  placeholder={`Ник запасного игрока #${idx + 1}`}
                  className="px-3 py-1.5 rounded-lg bg-slate-950 border border-slate-800 text-xs text-white font-mono focus:outline-none focus:border-indigo-500"
                />
              ))}
            </div>
          </div>

          {/* Extra Contact & Notes */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-400 mb-1">
                Дополнительная связь (Telegram)
              </label>
              <input
                type="text"
                value={captainContact}
                onChange={(e) => setCaptainContact(e.target.value)}
                placeholder="@username или телефон"
                className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-amber-500"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-400 mb-1">
                Заметки о команде
              </label>
              <input
                type="text"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Опыт, стиль игры, достижения"
                className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-amber-500"
              />
            </div>
          </div>

          <div className="pt-2">
            <button
              type="submit"
              disabled={loading}
              className="w-full py-3 rounded-xl font-bold text-xs uppercase tracking-wider bg-gradient-to-r from-amber-500 to-rose-600 hover:from-amber-400 hover:to-rose-500 text-slate-950 flex items-center justify-center gap-2 shadow-lg shadow-rose-950/40 transition-all disabled:opacity-50"
            >
              <Send className="w-4 h-4" />
              <span>{loading ? 'Проверка состава...' : teamToEdit ? 'Сохранить изменения' : 'Отправить заявку команды'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
