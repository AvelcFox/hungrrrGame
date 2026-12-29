'use client';

import {
  SingleEventDatabaseSchema,
  CurrentEvent,
  TeamRoster,
  MatchRecord,
  BanRecord,
  TimeoutRecord,
} from './types';

const STORAGE_KEY = 'cgc_event_arena_single_v2';

export const INITIAL_EVENT_DATA: SingleEventDatabaseSchema = {
  event: {
    id: 'current-event',
    title: 'CGC Hunger Games: Championship 2026',
    subtitle: 'Главный турнир сезона соревновательного ядра CGC',
    gameMode: 'Hunger Games Core (Fabric 1.21.x)',
    format: 'squad4',
    teamSize: 4,
    status: 'registration_open',
    maxSlots: 16,
    prizePool: '50 000 ₽ + Чемпионский кубок CGC',
    startDate: '2026-11-28T18:00:00Z',
    rules: 'Режим 4х4 (Сквады). Мирное время 5 минут. Механика лидеров: пока жив капитан команды, возрождение 5 секунд. Незер открывается на 10-й мин, закрывается на 18-й. Судная ночь: респавны отключены, динамическое сужение границы до 50 блоков.',
    bannerGradient: 'from-amber-600 via-rose-700 to-indigo-950',
  },
  teams: [
    {
      id: 'team-1',
      teamName: 'Shadow Hunters',
      tag: 'SHDW',
      captainNickname: 'DarkWarrior',
      captainDiscord: 'darkwarrior#1337',
      captainContact: 'Telegram: @darkwarrior',
      members: ['FrostBite', 'GhostBlade', 'SniperPro'],
      substitutes: ['ReserveX'],
      status: 'approved',
      seed: 1,
      score: 120,
      kills: 18,
      submittedAt: '2026-11-14T11:20:00Z',
      notes: 'Победители квалификации, сыгранный сквад.',
    },
    {
      id: 'team-2',
      teamName: 'Iron Vanguard',
      tag: 'IRON',
      captainNickname: 'IronGamer',
      captainDiscord: 'irongamer#9981',
      captainContact: 'TG: @iron_lead',
      members: ['ShieldMaster', 'AxeKing', 'HealerMax'],
      substitutes: ['Bulwark'],
      status: 'approved',
      seed: 2,
      score: 95,
      kills: 14,
      submittedAt: '2026-11-15T15:45:00Z',
      notes: 'Специализация: глухая оборона центра и захват Незера.',
    },
    {
      id: 'team-3',
      teamName: 'Cyber Phoenix',
      tag: 'PHNX',
      captainNickname: 'PhoenixLeader',
      captainDiscord: 'phoenix#4040',
      captainContact: '@phoenix_cgc',
      members: ['FlameBoy', 'AshMaker', 'SolarStrike'],
      substitutes: ['Ember'],
      status: 'approved',
      seed: 3,
      score: 80,
      kills: 12,
      submittedAt: '2026-11-16T19:10:00Z',
      notes: 'Агрессивный стиль, пуш с первых секунд PvP.',
    },
    {
      id: 'team-4',
      teamName: 'Northern Wolves',
      tag: 'WOLF',
      captainNickname: 'WolfAlpha',
      captainDiscord: 'wolf#0001',
      captainContact: 'TG: @wolf_alpha',
      members: ['SilverFang', 'Blizzard', 'ColdBreeze'],
      substitutes: [],
      status: 'approved',
      seed: 4,
      score: 65,
      kills: 9,
      submittedAt: '2026-11-17T12:00:00Z',
      notes: '',
    },
    {
      id: 'team-5',
      teamName: 'Neon Dragons',
      tag: 'DRGN',
      captainNickname: 'DragonSlayer',
      captainDiscord: 'dragon#2026',
      captainContact: '@dragons_lead',
      members: ['Wyvern', 'Ignis', 'ScaleArmor'],
      substitutes: ['Drake'],
      status: 'pending',
      score: 0,
      kills: 0,
      submittedAt: '2026-11-19T08:30:00Z',
      notes: 'Заявка ожидает подтверждения судей.',
    },
    {
      id: 'team-6',
      teamName: 'Vortex Syndicate',
      tag: 'VRTX',
      captainNickname: 'VortexMaster',
      captainDiscord: 'vortex#8888',
      captainContact: '@vortex_cgc',
      members: ['ZeroGravity', 'Pulse', 'Singularity'],
      substitutes: [],
      status: 'pending',
      score: 0,
      kills: 0,
      submittedAt: '2026-11-19T14:15:00Z',
      notes: '',
    },
  ],
  matches: [
    {
      id: 'match-1',
      matchNumber: 1,
      stageName: 'Раунд 1: Квалификационная высадка',
      playedAt: '2026-11-18T19:00:00Z',
      duration: '18:42 мин.',
      mapName: 'Arena Cornucopia v3',
      winnerTeam: 'Shadow Hunters',
      winnerRoster: ['DarkWarrior', 'FrostBite', 'GhostBlade', 'SniperPro'],
      mvpPlayer: 'GhostBlade',
      mvpKills: 6,
      replayId: 'cgc-replay-001.dat',
      summary: 'Shadow Hunters удержали лидера до конца матча и доминировали в Судной ночи благодаря контролю Незера.',
      scoreboard: [
        { placement: 1, teamName: 'Shadow Hunters', kills: 10, points: 60 },
        { placement: 2, teamName: 'Iron Vanguard', kills: 6, points: 45 },
        { placement: 3, teamName: 'Cyber Phoenix', kills: 5, points: 35 },
        { placement: 4, teamName: 'Northern Wolves', kills: 3, points: 20 },
      ],
    },
    {
      id: 'match-2',
      matchNumber: 2,
      stageName: 'Раунд 2: Битва за Незер',
      playedAt: '2026-11-19T20:30:00Z',
      duration: '21:15 мин.',
      mapName: 'Crimson Forest Arena',
      winnerTeam: 'Iron Vanguard',
      winnerRoster: ['IronGamer', 'ShieldMaster', 'AxeKing', 'HealerMax'],
      mvpPlayer: 'ShieldMaster',
      mvpKills: 5,
      replayId: 'cgc-replay-002.dat',
      summary: 'Iron Vanguard заблокировали портал Незера на 18-й минуте, заперев двух игроков оппонентов, и выиграли финал.',
      scoreboard: [
        { placement: 1, teamName: 'Iron Vanguard', kills: 8, points: 50 },
        { placement: 2, teamName: 'Shadow Hunters', kills: 8, points: 40 },
        { placement: 3, teamName: 'Cyber Phoenix', kills: 7, points: 30 },
        { placement: 4, teamName: 'Northern Wolves', kills: 6, points: 25 },
      ],
    },
  ],
  bans: [
    {
      id: 'ban-1',
      nickname: 'XRayMaster99',
      uuid: '4f2e8b11-92b1-4f1a-b333-662ad7710001',
      reason: 'Использование стороннего ПО (KillAura, X-Ray) на квалификации',
      bannedBy: 'CGC-Anticheat / HeadAdmin',
      bannedAt: '2026-11-08T14:15:00Z',
      evidence: 'Реплей cgc-match-4819.dat (таймкод 12:44)',
      active: true,
    },
    {
      id: 'ban-2',
      nickname: 'ToxicBoi',
      uuid: '8a1290bb-1133-4cc0-9ef2-111188330002',
      reason: 'Грубые оскорбления участников, неспортивное поведение и саботаж матча',
      bannedBy: 'Admin_Raven',
      bannedAt: '2026-11-11T19:40:00Z',
      evidence: 'Логи глобального чата и жалобы капитанов',
      active: true,
    },
    {
      id: 'ban-3',
      nickname: 'FlyHacker_OG',
      uuid: '2b77a001-44ff-4201-9988-554433221100',
      reason: 'Модифицированный клиент (Fly / Packet Exploit)',
      bannedBy: 'Chief_Judge',
      bannedAt: '2026-10-29T21:10:00Z',
      evidence: 'Серверный реплей #102',
      active: true,
    },
  ],
  timeouts: [
    {
      id: 'timeout-1',
      nickname: 'RageQuitter',
      uuid: '99aa88bb-1122-3344-5566-778899aabbcc',
      reason: 'Умышленный лив во время активного матча (дисквалификация на 7 дней)',
      issuedBy: 'TournamentRef_Alex',
      issuedAt: '2026-11-18T16:00:00Z',
      expiresAt: '2026-11-25T16:00:00Z',
      active: true,
    },
    {
      id: 'timeout-2',
      nickname: 'LateArrival',
      uuid: '33bb44cc-55dd-66ee-77ff-889900aabbcc',
      reason: 'Опоздание на сбор лобби более чем на 15 минут',
      issuedBy: 'Admin_Raven',
      issuedAt: '2026-11-19T10:00:00Z',
      expiresAt: '2026-11-22T10:00:00Z',
      active: true,
    },
    {
      id: 'timeout-3',
      nickname: 'ChatSpammer',
      uuid: '11223344-5566-7788-99aa-bbccddeeff00',
      reason: 'Флуд и спам в официальном Discord турнира',
      issuedBy: 'Moderator_K',
      issuedAt: '2026-11-10T12:00:00Z',
      expiresAt: '2026-11-13T12:00:00Z',
      active: false,
    },
  ],
};

export function getStoredData(): SingleEventDatabaseSchema {
  if (typeof window === 'undefined') {
    return INITIAL_EVENT_DATA;
  }

  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(INITIAL_EVENT_DATA));
      return INITIAL_EVENT_DATA;
    }
    const parsed = JSON.parse(raw);
    if (!parsed.event || !parsed.teams || !parsed.matches) {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(INITIAL_EVENT_DATA));
      return INITIAL_EVENT_DATA;
    }
    return parsed as SingleEventDatabaseSchema;
  } catch (err) {
    console.warn('Failed to parse localStorage data, falling back to seed', err);
    return INITIAL_EVENT_DATA;
  }
}

export function saveStoredData(data: SingleEventDatabaseSchema): void {
  if (typeof window === 'undefined') return;
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
  } catch (err) {
    console.error('Failed to save data to localStorage', err);
  }
}

export function resetStoredData(): SingleEventDatabaseSchema {
  if (typeof window !== 'undefined') {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(INITIAL_EVENT_DATA));
  }
  return INITIAL_EVENT_DATA;
}

export function exportDatabaseJson(): string {
  const db = getStoredData();
  return JSON.stringify(db, null, 2);
}

export function importDatabaseJson(jsonString: string): boolean {
  try {
    const parsed = JSON.parse(jsonString) as SingleEventDatabaseSchema;
    if (parsed.event && parsed.teams && parsed.matches && parsed.bans) {
      saveStoredData(parsed);
      return true;
    }
    return false;
  } catch {
    return false;
  }
}

// Проверка ограничений (баны и таймауты)
export function checkPlayerRestriction(
  nickname: string,
  targetDate?: string,
  customDb?: SingleEventDatabaseSchema
): { restricted: boolean; reason?: string; type?: 'ban' | 'timeout'; expiresAt?: string } {
  const db = customDb || getStoredData();
  const lowerNick = nickname.trim().toLowerCase();

  // 1. Постоянный бан
  const activeBan = db.bans.find(
    (b) => b.active && b.nickname.trim().toLowerCase() === lowerNick
  );
  if (activeBan) {
    return {
      restricted: true,
      reason: `Перманентный бан: ${activeBan.reason} (выдан ${new Date(activeBan.bannedAt).toLocaleDateString('ru-RU')})`,
      type: 'ban',
    };
  }

  // 2. Временное ограничение
  const now = new Date();
  const checkTime = targetDate ? new Date(targetDate).getTime() : now.getTime();

  const activeTimeout = db.timeouts.find((t) => {
    if (!t.active) return false;
    if (t.nickname.trim().toLowerCase() !== lowerNick) return false;
    const expTime = new Date(t.expiresAt).getTime();
    return expTime > now.getTime() || (targetDate && expTime >= checkTime);
  });

  if (activeTimeout) {
    return {
      restricted: true,
      reason: `Временное ограничение до ${new Date(activeTimeout.expiresAt).toLocaleString('ru-RU')}: ${activeTimeout.reason}`,
      type: 'timeout',
      expiresAt: activeTimeout.expiresAt,
    };
  }

  return { restricted: false };
}

// ----------------- CRUD ДЛЯ КОМАНД И СОСТАВОВ -----------------

export function registerOrUpdateTeam(teamData: {
  id?: string;
  teamName: string;
  tag?: string;
  captainNickname: string;
  captainDiscord: string;
  captainContact?: string;
  members: string[];
  substitutes: string[];
  notes?: string;
}): { success: boolean; error?: string; team?: TeamRoster } {
  const db = getStoredData();
  const cleanCaptain = teamData.captainNickname.trim();
  const cleanTeamName = teamData.teamName.trim();
  const cleanMembers = teamData.members.map((m) => m.trim()).filter(Boolean);
  const cleanSubs = teamData.substitutes.map((s) => s.trim()).filter(Boolean);
  const allNicks = [cleanCaptain, ...cleanMembers, ...cleanSubs];

  if (!cleanCaptain) {
    return { success: false, error: 'Укажите ник капитана' };
  }
  if (!cleanTeamName) {
    return { success: false, error: 'Укажите название команды' };
  }

  // Проверка дубликатов ников
  const lowerNicks = allNicks.map((n) => n.toLowerCase());
  if (new Set(lowerNicks).size !== lowerNicks.length) {
    return { success: false, error: 'Один и тот же ник указан несколько раз в составе' };
  }

  // Проверка по бан-листу и таймаутам
  for (const nick of allNicks) {
    const check = checkPlayerRestriction(nick, db.event.startDate, db);
    if (check.restricted) {
      return {
        success: false,
        error: `Игрок «${nick}» не может участвовать! ${check.reason}`,
      };
    }
  }

  // Проверка пересечения с другими командами
  const conflict = db.teams.find((t) => {
    if (teamData.id && t.id === teamData.id) return false;
    const tNicks = [t.captainNickname, ...t.members, ...t.substitutes].map((n) => n.toLowerCase());
    return lowerNicks.some((nick) => tNicks.includes(nick));
  });

  if (conflict) {
    return {
      success: false,
      error: `Один из игроков уже зарегистрирован в команде «${conflict.teamName}»`,
    };
  }

  const tag = teamData.tag?.trim().toUpperCase() || cleanTeamName.slice(0, 4).toUpperCase();

  if (teamData.id) {
    // Редактирование
    const idx = db.teams.findIndex((t) => t.id === teamData.id);
    if (idx !== -1) {
      db.teams[idx] = {
        ...db.teams[idx],
        teamName: cleanTeamName,
        tag,
        captainNickname: cleanCaptain,
        captainDiscord: teamData.captainDiscord.trim(),
        captainContact: teamData.captainContact?.trim(),
        members: cleanMembers,
        substitutes: cleanSubs,
        notes: teamData.notes?.trim(),
      };
      saveStoredData(db);
      return { success: true, team: db.teams[idx] };
    }
  }

  // Создание новой
  const approvedCount = db.teams.filter((t) => t.status === 'approved').length;
  const newTeam: TeamRoster = {
    id: `team-${Date.now()}`,
    teamName: cleanTeamName,
    tag,
    captainNickname: cleanCaptain,
    captainDiscord: teamData.captainDiscord.trim(),
    captainContact: teamData.captainContact?.trim(),
    members: cleanMembers,
    substitutes: cleanSubs,
    status: 'pending',
    seed: approvedCount + 1,
    score: 0,
    kills: 0,
    submittedAt: new Date().toISOString(),
    notes: teamData.notes?.trim(),
  };

  db.teams.push(newTeam);
  saveStoredData(db);
  return { success: true, team: newTeam };
}

export function setTeamStatus(teamId: string, status: 'approved' | 'rejected' | 'pending', rejectReason?: string) {
  const db = getStoredData();
  const idx = db.teams.findIndex((t) => t.id === teamId);
  if (idx === -1) return false;

  db.teams[idx].status = status;
  if (status === 'rejected') {
    db.teams[idx].rejectReason = rejectReason || 'Отклонено судейской коллегией';
  } else {
    delete db.teams[idx].rejectReason;
  }

  saveStoredData(db);
  return true;
}

export function deleteTeam(teamId: string) {
  const db = getStoredData();
  db.teams = db.teams.filter((t) => t.id !== teamId);
  saveStoredData(db);
  return true;
}

// ----------------- CRUD ДЛЯ ИСТОРИИ МАТЧЕЙ -----------------

export function addMatchRecord(matchData: Omit<MatchRecord, 'id'>) {
  const db = getStoredData();
  const newMatch: MatchRecord = {
    ...matchData,
    id: `match-${Date.now()}`,
  };

  db.matches.unshift(newMatch);

  // Обновляем очки и киллы команд по результатам матча
  for (const entry of matchData.scoreboard) {
    const team = db.teams.find((t) => t.teamName.toLowerCase() === entry.teamName.toLowerCase());
    if (team) {
      team.score += entry.points;
      team.kills += entry.kills;
    }
  }

  saveStoredData(db);
  return newMatch;
}

export function deleteMatchRecord(matchId: string) {
  const db = getStoredData();
  db.matches = db.matches.filter((m) => m.id !== matchId);
  saveStoredData(db);
  return true;
}

// ----------------- CRUD ДЛЯ ТЕКУЩЕГО ИВЕНТА -----------------

export function updateCurrentEvent(updates: Partial<CurrentEvent>) {
  const db = getStoredData();
  db.event = { ...db.event, ...updates };
  saveStoredData(db);
  return db.event;
}

// ----------------- CRUD ДЛЯ БАНОВ И ТАЙМАУТОВ -----------------

export function addBanLocal(ban: Omit<BanRecord, 'id' | 'bannedAt' | 'active'>) {
  const db = getStoredData();
  const newBan: BanRecord = {
    ...ban,
    id: `ban-${Date.now()}`,
    bannedAt: new Date().toISOString(),
    active: true,
  };
  db.bans.unshift(newBan);
  saveStoredData(db);
  return newBan;
}

export function toggleBanLocal(banId: string) {
  const db = getStoredData();
  const ban = db.bans.find((b) => b.id === banId);
  if (!ban) return false;
  ban.active = !ban.active;
  saveStoredData(db);
  return true;
}

export function deleteBanLocal(banId: string) {
  const db = getStoredData();
  db.bans = db.bans.filter((b) => b.id !== banId);
  saveStoredData(db);
  return true;
}

export function addTimeoutLocal(data: {
  nickname: string;
  uuid?: string;
  reason: string;
  durationHours?: number;
  customExpiresAt?: string;
  issuedBy?: string;
}) {
  const db = getStoredData();
  let expiresAt: string;
  if (data.customExpiresAt) {
    expiresAt = new Date(data.customExpiresAt).toISOString();
  } else {
    const hours = data.durationHours || 72;
    expiresAt = new Date(Date.now() + hours * 3600 * 1000).toISOString();
  }

  const newTimeout: TimeoutRecord = {
    id: `timeout-${Date.now()}`,
    nickname: data.nickname.trim(),
    uuid: data.uuid?.trim(),
    reason: data.reason.trim(),
    issuedBy: data.issuedBy?.trim() || 'Судейская коллегия CGC',
    issuedAt: new Date().toISOString(),
    expiresAt,
    active: true,
  };

  db.timeouts.unshift(newTimeout);
  saveStoredData(db);
  return newTimeout;
}

export function toggleTimeoutLocal(timeoutId: string) {
  const db = getStoredData();
  const t = db.timeouts.find((item) => item.id === timeoutId);
  if (!t) return false;
  t.active = !t.active;
  saveStoredData(db);
  return true;
}

export function deleteTimeoutLocal(timeoutId: string) {
  const db = getStoredData();
  db.timeouts = db.timeouts.filter((t) => t.id !== timeoutId);
  saveStoredData(db);
  return true;
}
