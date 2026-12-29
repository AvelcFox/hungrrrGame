import { NextResponse } from 'next/server';
import { readDb, writeDb } from '@/lib/db';

export async function GET(
  _request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  const db = readDb();
  const tournament = db.tournaments.find((t) => t.id === id);

  if (!tournament) {
    return NextResponse.json({ error: 'Турнир не найден' }, { status: 404 });
  }

  const season = db.seasons.find((s) => s.id === tournament.seasonId);
  const applications = db.applications.filter((a) => a.tournamentId === tournament.id);

  const approved = applications.filter((a) => a.status === 'approved');
  const pending = applications.filter((a) => a.status === 'pending');
  const rejected = applications.filter((a) => a.status === 'rejected');

  return NextResponse.json({
    tournament: {
      ...tournament,
      seasonName: season ? season.name : 'Без сезона',
    },
    applications: {
      all: applications,
      approved,
      pending,
      rejected,
      totalCount: applications.length,
      approvedCount: approved.length,
      pendingCount: pending.length,
      remainingSlots: Math.max(0, tournament.maxSlots - approved.length),
    },
  });
}

export async function PATCH(
  request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  try {
    const body = await request.json();
    const db = readDb();
    const index = db.tournaments.findIndex((t) => t.id === id);

    if (index === -1) {
      return NextResponse.json({ error: 'Турнир не найден' }, { status: 404 });
    }

    db.tournaments[index] = {
      ...db.tournaments[index],
      ...body,
    };

    writeDb(db);
    return NextResponse.json({ tournament: db.tournaments[index] });
  } catch (err) {
    console.error('Error updating tournament', err);
    return NextResponse.json({ error: 'Ошибка обновления турнира' }, { status: 500 });
  }
}

export async function DELETE(
  _request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  const db = readDb();
  const exists = db.tournaments.some((t) => t.id === id);

  if (!exists) {
    return NextResponse.json({ error: 'Турнир не найден' }, { status: 404 });
  }

  db.tournaments = db.tournaments.filter((t) => t.id !== id);
  db.applications = db.applications.filter((a) => a.tournamentId !== id);
  writeDb(db);

  return NextResponse.json({ success: true });
}
