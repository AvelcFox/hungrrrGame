import { NextResponse } from 'next/server';
import { readDb, writeDb } from '@/lib/db';
import { Tournament } from '@/lib/types';

export async function GET(request: Request) {
  const { searchParams } = new URL(request.url);
  const seasonId = searchParams.get('seasonId');
  const status = searchParams.get('status');

  const db = readDb();
  let tournaments = db.tournaments;

  if (seasonId) {
    tournaments = tournaments.filter((t) => t.seasonId === seasonId);
  }
  if (status) {
    tournaments = tournaments.filter((t) => t.status === status);
  }

  // Обогащаем турниры статистикой заявок
  const enriched = tournaments.map((t) => {
    const apps = db.applications.filter((a) => a.tournamentId === t.id);
    const approved = apps.filter((a) => a.status === 'approved');
    const pending = apps.filter((a) => a.status === 'pending');
    const season = db.seasons.find((s) => s.id === t.seasonId);

    return {
      ...t,
      seasonName: season ? season.name : 'Без сезона',
      stats: {
        totalApplications: apps.length,
        approvedCount: approved.length,
        pendingCount: pending.length,
        remainingSlots: Math.max(0, t.maxSlots - approved.length),
        isFull: approved.length >= t.maxSlots,
      },
    };
  });

  return NextResponse.json({ tournaments: enriched, seasons: db.seasons });
}

export async function POST(request: Request) {
  try {
    const body = await request.json();
    const { title, seasonId, gameMode, format, teamSize, maxSlots, prizePool, startDate, rules } = body;

    if (!title || !seasonId || !format || !maxSlots) {
      return NextResponse.json({ error: 'Заполните обязательные поля турнира' }, { status: 400 });
    }

    const db = readDb();
    const newTournament: Tournament = {
      id: `tour-${Date.now()}`,
      seasonId,
      title: title.trim(),
      gameMode: gameMode?.trim() || 'Hunger Games (CGC Core)',
      format,
      teamSize: Number(teamSize) || 1,
      status: 'registration_open',
      maxSlots: Number(maxSlots),
      prizePool: prizePool?.trim() || 'Почетный кубок',
      startDate: startDate || new Date(Date.now() + 7 * 86400000).toISOString(),
      rules: rules?.trim() || 'Стандартные правила CGC Hunger Games.',
      bannerGradient: 'from-amber-600 via-rose-700 to-indigo-950',
      createdAt: new Date().toISOString(),
    };

    db.tournaments.unshift(newTournament);
    writeDb(db);

    return NextResponse.json({ tournament: newTournament }, { status: 201 });
  } catch (err) {
    console.error('Error creating tournament', err);
    return NextResponse.json({ error: 'Ошибка сервера при создании турнира' }, { status: 500 });
  }
}
