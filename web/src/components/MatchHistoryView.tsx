'use client';

import React, { useState } from 'react';
import { Trophy, Swords, Clock, Film, Award, MapPin, Plus, Trash2, ChevronDown, ChevronUp, Copy, Check } from 'lucide-react';
import { MatchRecord, TeamRoster } from '@/lib/types';
import { addMatchRecord, deleteMatchRecord } from '@/lib/tournamentService';

interface MatchHistoryViewProps {
  matches: MatchRecord[];
  teams: TeamRoster[];
  isAdmin: boolean;
  onRefresh: () => void;
}

export const MatchHistoryView: React.FC<MatchHistoryViewProps> = ({
  matches,
  teams,
  isAdmin,
  onRefresh,
}) => {
  const [expandedMatchId, setExpandedMatchId] = useState<string | null>(matches[0]?.id || null);
  const [copiedReplay, setCopiedReplay] = useState<string | null>(null);

  // New Match Modal
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [stageName, setStageName] = useState('Раунд 3: Полуфинал');
  const [duration, setDuration] = useState('19:40 мин.');
  const [mapName, setMapName] = useState('Arena Cornucopia v3');
  const [winnerTeam, setWinnerTeam] = useState(teams[0]?.teamName || '');
  const [mvpPlayer, setMvpPlayer] = useState('');
  const [mvpKills, setMvpKills] = useState('5');
  const [replayId, setReplayId] = useState(`cgc-replay-00${matches.length + 1}.dat`);
  const [summary, setSummary] = useState('');

  const copyCommand = (id: string) => {
    navigator.clipboard.writeText(`/replay play ${id}`);
    setCopiedReplay(id);
    setTimeout(() => setCopiedReplay(null), 2000);
  };

  const handleDelete = (id: string) => {
    if (confirm('Удалить эту запись матча из истории?')) {
      deleteMatchRecord(id);
      onRefresh();
    }
  };

  const handleCreateMatch = (e: React.FormEvent) => {
    e.preventDefault();
    const winningTeamObj = teams.find((t) => t.teamName.toLowerCase() === winnerTeam.toLowerCase());
    const winnerRoster = winningTeamObj
      ? [winningTeamObj.captainNickname, ...winningTeamObj.members]
      : [];

    // Генерируем сбалансированный скорборд
    const scoreboard = teams.filter((t) => t.status === 'approved').slice(0, 4).map((t, idx) => ({
      placement: idx + 1,
      teamName: t.teamName,
      kills: idx === 0 ? 9 : Math.max(1, 8 - idx * 2),
      points: idx === 0 ? 50 : Math.max(10, 45 - idx * 10),
    }));

    addMatchRecord({
      matchNumber: matches.length + 1,
      stageName: stageName.trim(),
      playedAt: new Date().toISOString(),
      duration: duration.trim(),
      mapName: mapName.trim(),
      winnerTeam: winnerTeam.trim(),
      winnerRoster,
      mvpPlayer: mvpPlayer.trim() || winningTeamObj?.captainNickname || 'Player',
      mvpKills: Number(mvpKills) || 5,
      replayId: replayId.trim() || undefined,
      scoreboard,
      summary: summary.trim() || undefined,
    });

    setIsAddModalOpen(false);
    onRefresh();
  };

  return (
    <div className="space-y-6">
      {/* Header Bar */}
      <div className="p-5 rounded-2xl bg-slate-900/70 border border-slate-800 shadow-xl flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <div className="p-2 rounded-xl bg-purple-500/10 text-purple-400 border border-purple-500/20">
              <Film className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-xl font-black text-white flex items-center gap-2">
                <span>История и результаты матчей</span>
                <span className="text-xs font-mono font-semibold px-2 py-0.5 rounded-full bg-slate-800 text-slate-300">
                  {matches.length} сыграно
                </span>
              </h2>
              <p className="text-xs text-slate-400 mt-0.5">
                Итоговые протоколы раундов, MVP матчей, таблицы фрагов и привязка серверных записей реплеев CGC.
              </p>
            </div>
          </div>
        </div>

        {isAdmin && (
          <button
            onClick={() => setIsAddModalOpen(true)}
            className="flex items-center gap-2 px-4 py-2.5 rounded-xl bg-gradient-to-r from-purple-600 to-indigo-600 hover:from-purple-500 hover:to-indigo-500 text-white font-bold text-xs uppercase tracking-wider shadow-lg shadow-purple-950/40 transition-all shrink-0"
          >
            <Plus className="w-4 h-4" />
            <span>Внести результат матча</span>
          </button>
        )}
      </div>

      {/* Matches List */}
      {matches.length === 0 ? (
        <div className="py-16 text-center rounded-2xl border border-slate-800 bg-slate-900/40 text-slate-400 text-xs">
          Матчи текущего ивента еще не начались. Результаты появятся здесь после завершения первого раунда!
        </div>
      ) : (
        <div className="space-y-4">
          {matches.map((match) => {
            const isExpanded = expandedMatchId === match.id;

            return (
              <div
                key={match.id}
                className="rounded-2xl bg-slate-900/80 border border-slate-800 hover:border-slate-700/80 transition-all shadow-xl overflow-hidden"
              >
                {/* Match Summary Header */}
                <div
                  onClick={() => setExpandedMatchId(isExpanded ? null : match.id)}
                  className="p-5 flex flex-col md:flex-row items-start md:items-center justify-between gap-4 cursor-pointer hover:bg-slate-850/30 transition-colors"
                >
                  <div className="flex items-start gap-4">
                    <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-amber-500/20 to-purple-500/20 border border-amber-500/30 flex flex-col items-center justify-center shrink-0">
                      <span className="text-[10px] text-amber-400 uppercase font-black">Матч</span>
                      <span className="text-lg font-black text-white">#{match.matchNumber}</span>
                    </div>

                    <div>
                      <div className="flex items-center gap-2 flex-wrap">
                        <h3 className="text-base font-black text-white">{match.stageName}</h3>
                        <span className="text-xs px-2 py-0.5 rounded-md bg-slate-800 text-slate-400 font-medium flex items-center gap-1">
                          <MapPin className="w-3 h-3 text-rose-400" />
                          <span>{match.mapName}</span>
                        </span>
                      </div>

                      <div className="flex items-center gap-3 text-xs text-slate-400 mt-1">
                        <span className="flex items-center gap-1">
                          <Clock className="w-3.5 h-3.5 text-blue-400" />
                          <span>{match.duration}</span>
                        </span>
                        <span>•</span>
                        <span>
                          {new Date(match.playedAt).toLocaleDateString('ru-RU', {
                            day: 'numeric',
                            month: 'short',
                            hour: '2-digit',
                            minute: '2-digit',
                          })}
                        </span>
                      </div>
                    </div>
                  </div>

                  {/* Winner & MVP preview */}
                  <div className="flex items-center gap-4 w-full md:w-auto justify-between md:justify-end border-t md:border-t-0 pt-3 md:pt-0 border-slate-800">
                    <div className="flex items-center gap-2 bg-amber-500/10 px-3 py-1.5 rounded-xl border border-amber-500/20">
                      <Trophy className="w-4 h-4 text-amber-400" />
                      <div>
                        <div className="text-[9px] uppercase tracking-wider text-amber-400 font-bold">
                          Победитель
                        </div>
                        <div className="text-xs font-black text-white">{match.winnerTeam}</div>
                      </div>
                    </div>

                    <div className="flex items-center gap-2 bg-purple-500/10 px-3 py-1.5 rounded-xl border border-purple-500/20">
                      <Award className="w-4 h-4 text-purple-400" />
                      <div>
                        <div className="text-[9px] uppercase tracking-wider text-purple-400 font-bold">
                          MVP Матча
                        </div>
                        <div className="text-xs font-bold text-white">
                          {match.mvpPlayer} ({match.mvpKills}K)
                        </div>
                      </div>
                    </div>

                    <div className="text-slate-400 p-1">
                      {isExpanded ? <ChevronUp className="w-5 h-5" /> : <ChevronDown className="w-5 h-5" />}
                    </div>
                  </div>
                </div>

                {/* Expanded Details: Roster, Scoreboard, Replay */}
                {isExpanded && (
                  <div className="p-5 border-t border-slate-800 bg-slate-950/60 space-y-4">
                    {/* Winner Team Roster Avatars */}
                    {match.winnerRoster && match.winnerRoster.length > 0 && (
                      <div className="p-4 rounded-xl bg-gradient-to-r from-amber-950/20 to-purple-950/20 border border-amber-500/20">
                        <span className="text-[10px] uppercase font-bold text-amber-400 tracking-wider block mb-2">
                          Состав победителей раунда:
                        </span>
                        <div className="flex flex-wrap gap-3">
                          {match.winnerRoster.map((player, pIdx) => (
                            <div
                              key={pIdx}
                              className="flex items-center gap-2 px-2.5 py-1.5 rounded-lg bg-slate-900/80 border border-amber-500/30 text-xs"
                            >
                              <img
                                src={`https://mc-heads.net/avatar/${player}/24`}
                                alt={player}
                                className="w-6 h-6 rounded bg-slate-950"
                              />
                              <span className="font-mono font-bold text-amber-200">{player}</span>
                              {player.toLowerCase() === match.mvpPlayer.toLowerCase() && (
                                <span className="text-[9px] px-1 rounded bg-amber-400 text-slate-950 font-bold">
                                  MVP
                                </span>
                              )}
                            </div>
                          ))}
                        </div>
                      </div>
                    )}

                    {/* Summary text */}
                    {match.summary && (
                      <p className="text-xs text-slate-300 leading-relaxed bg-slate-900/40 p-3 rounded-xl border border-slate-800">
                        {match.summary}
                      </p>
                    )}

                    {/* Scoreboard Table */}
                    <div>
                      <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider block mb-2">
                        Итоговая таблица раунда (Scoreboard):
                      </span>
                      <div className="overflow-x-auto rounded-xl border border-slate-800">
                        <table className="w-full text-left text-xs">
                          <thead className="bg-slate-900 text-slate-400 uppercase text-[10px] tracking-wider border-b border-slate-800">
                            <tr>
                              <th className="py-2.5 px-4">Место</th>
                              <th className="py-2.5 px-4">Команда</th>
                              <th className="py-2.5 px-4 text-center">Убийства (Kills)</th>
                              <th className="py-2.5 px-4 text-right">Очки (Points)</th>
                            </tr>
                          </thead>
                          <tbody className="divide-y divide-slate-800/60 bg-slate-950/40">
                            {match.scoreboard.map((entry) => (
                              <tr key={entry.placement} className="hover:bg-slate-900/30">
                                <td className="py-2.5 px-4 font-bold">
                                  {entry.placement === 1 ? (
                                    <span className="text-amber-400 flex items-center gap-1">
                                      <Trophy className="w-3.5 h-3.5" /> 1-е место
                                    </span>
                                  ) : (
                                    <span className="text-slate-400">#{entry.placement}</span>
                                  )}
                                </td>
                                <td className="py-2.5 px-4 font-bold text-white">
                                  {entry.teamName}
                                </td>
                                <td className="py-2.5 px-4 text-center font-mono text-rose-400">
                                  {entry.kills}
                                </td>
                                <td className="py-2.5 px-4 text-right font-mono font-bold text-amber-300">
                                  +{entry.points} pts
                                </td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    </div>

                    {/* Replay ID & Server Command */}
                    {match.replayId && (
                      <div className="p-3 rounded-xl bg-slate-900 border border-slate-800 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-2 text-xs">
                        <div className="flex items-center gap-2 text-slate-300">
                          <Film className="w-4 h-4 text-indigo-400 shrink-0" />
                          <span>Серверный реплей: <strong className="text-white font-mono">{match.replayId}</strong></span>
                        </div>

                        <button
                          onClick={() => copyCommand(match.replayId!)}
                          className="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-indigo-300 font-mono text-xs flex items-center gap-1.5 transition-colors"
                          title="Скопировать команду воспроизведения в игре"
                        >
                          {copiedReplay === match.replayId ? (
                            <>
                              <Check className="w-3.5 h-3.5 text-emerald-400" />
                              <span className="text-emerald-300">Скопировано!</span>
                            </>
                          ) : (
                            <>
                              <Copy className="w-3.5 h-3.5" />
                              <span>/replay play {match.replayId}</span>
                            </>
                          )}
                        </button>
                      </div>
                    )}

                    {/* Admin Delete */}
                    {isAdmin && (
                      <div className="flex justify-end pt-2 border-t border-slate-900">
                        <button
                          onClick={() => handleDelete(match.id)}
                          className="px-3 py-1.5 rounded-lg text-rose-400 hover:bg-rose-950/40 text-xs flex items-center gap-1 transition-colors"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                          <span>Удалить этот матч</span>
                        </button>
                      </div>
                    )}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* Add Match Modal */}
      {isAddModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-sm">
          <div className="w-full max-w-lg bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-2xl">
            <h3 className="text-lg font-black text-white flex items-center gap-2">
              <Film className="w-5 h-5 text-purple-400" />
              <span>Внести результат сыгранного матча</span>
            </h3>

            <form onSubmit={handleCreateMatch} className="mt-4 space-y-3.5">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1">
                    Стадия / Название раунда <span className="text-purple-400">*</span>
                  </label>
                  <input
                    type="text"
                    required
                    value={stageName}
                    onChange={(e) => setStageName(e.target.value)}
                    placeholder="Раунд 2, Полуфинал, Финал"
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-purple-500"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1">
                    Длительность матча
                  </label>
                  <input
                    type="text"
                    value={duration}
                    onChange={(e) => setDuration(e.target.value)}
                    placeholder="Например: 19:40 мин."
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-purple-500"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1">
                    Карта арены
                  </label>
                  <input
                    type="text"
                    value={mapName}
                    onChange={(e) => setMapName(e.target.value)}
                    placeholder="Arena Cornucopia v3"
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-purple-500"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1">
                    Победившая команда <span className="text-purple-400">*</span>
                  </label>
                  <select
                    value={winnerTeam}
                    onChange={(e) => setWinnerTeam(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-purple-500"
                  >
                    {teams.map((t) => (
                      <option key={t.id} value={t.teamName}>
                        {t.teamName}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1">
                    MVP игрок раунда
                  </label>
                  <input
                    type="text"
                    value={mvpPlayer}
                    onChange={(e) => setMvpPlayer(e.target.value)}
                    placeholder="Никнейм лучшего игрока"
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white font-mono focus:outline-none focus:border-purple-500"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1">
                    Фраги MVP
                  </label>
                  <input
                    type="number"
                    value={mvpKills}
                    onChange={(e) => setMvpKills(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-purple-500"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">
                  ID записи реплея (CGC Replay Module)
                </label>
                <input
                  type="text"
                  value={replayId}
                  onChange={(e) => setReplayId(e.target.value)}
                  placeholder="cgc-replay-003.dat"
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white font-mono focus:outline-none focus:border-purple-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-400 mb-1">
                  Краткие итоги и хайлайты
                </label>
                <textarea
                  rows={2}
                  value={summary}
                  onChange={(e) => setSummary(e.target.value)}
                  placeholder="Интересные моменты матча..."
                  className="w-full px-3 py-2 rounded-xl bg-slate-950 border border-slate-800 text-xs text-white focus:outline-none focus:border-purple-500"
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setIsAddModalOpen(false)}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-400 hover:text-white"
                >
                  Отмена
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 rounded-xl bg-purple-600 hover:bg-purple-500 text-white font-bold text-xs uppercase tracking-wider"
                >
                  Записать результат
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
