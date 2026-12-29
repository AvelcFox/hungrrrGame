export type TournamentFormat = 'solo' | 'duo' | 'squad4' | 'team';
export type EventStatus = 'registration_open' | 'in_progress' | 'completed';
export type TeamStatus = 'pending' | 'approved' | 'rejected';

export interface CurrentEvent {
  id: string;
  title: string;
  subtitle: string;
  gameMode: string;
  format: TournamentFormat;
  teamSize: number;
  status: EventStatus;
  maxSlots: number;
  prizePool: string;
  startDate: string;
  rules: string;
  bannerGradient: string;
}

export interface TeamRoster {
  id: string;
  teamName: string;
  tag: string;
  captainNickname: string;
  captainDiscord: string;
  captainContact?: string;
  members: string[]; // Основной состав (ники Minecraft)
  substitutes: string[]; // Запасные игроки
  status: TeamStatus;
  rejectReason?: string;
  seed?: number;
  score: number;
  kills: number;
  submittedAt: string;
  notes?: string;
}

export interface MatchScoreboardEntry {
  placement: number;
  teamName: string;
  kills: number;
  points: number;
}

export interface MatchRecord {
  id: string;
  matchNumber: number;
  stageName: string; // e.g. "Матч #1: Отборочный", "Гранд-Финал"
  playedAt: string;
  duration: string; // e.g. "19:24"
  mapName: string;
  winnerTeam: string;
  winnerRoster: string[];
  mvpPlayer: string;
  mvpKills: number;
  replayId?: string; // e.g. "cgc-replay-042.dat"
  scoreboard: MatchScoreboardEntry[];
  summary?: string;
}

export interface BanRecord {
  id: string;
  nickname: string;
  uuid?: string;
  reason: string;
  bannedBy: string;
  bannedAt: string;
  evidence?: string;
  active: boolean;
}

export interface TimeoutRecord {
  id: string;
  nickname: string;
  uuid?: string;
  reason: string;
  issuedBy: string;
  issuedAt: string;
  expiresAt: string;
  active: boolean;
}

export interface SingleEventDatabaseSchema {
  event: CurrentEvent;
  teams: TeamRoster[];
  matches: MatchRecord[];
  bans: BanRecord[];
  timeouts: TimeoutRecord[];
}
