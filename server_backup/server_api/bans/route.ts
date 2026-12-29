import { NextResponse } from 'next/server';
import { readDb, writeDb } from '@/lib/db';
import { BanRecord } from '@/lib/types';

export async function GET(request: Request) {
  const { searchParams } = new URL(request.url);
  const search = searchParams.get('search')?.toLowerCase();
  const activeOnly = searchParams.get('active');

  const db = readDb();
  let list = db.bans;

  if (activeOnly === 'true') {
    list = list.filter((b) => b.active);
  } else if (activeOnly === 'false') {
    list = list.filter((b) => !b.active);
  }

  if (search) {
    list = list.filter(
      (b) =>
        b.nickname.toLowerCase().includes(search) ||
        b.reason.toLowerCase().includes(search) ||
        (b.uuid && b.uuid.toLowerCase().includes(search))
    );
  }

  return NextResponse.json({ bans: list });
}

export async function POST(request: Request) {
  try {
    const body = await request.json();
    const { nickname, uuid, reason, bannedBy, evidence } = body;

    if (!nickname || !nickname.trim()) {
      return NextResponse.json({ error: 'Укажите никнейм нарушителя' }, { status: 400 });
    }

    if (!reason || !reason.trim()) {
      return NextResponse.json({ error: 'Укажите причину блокировки' }, { status: 400 });
    }

    const db = readDb();
    const newBan: BanRecord = {
      id: `ban-${Date.now()}`,
      nickname: nickname.trim(),
      uuid: uuid?.trim() || undefined,
      reason: reason.trim(),
      bannedBy: bannedBy?.trim() || 'Администратор турнира',
      bannedAt: new Date().toISOString(),
      evidence: evidence?.trim() || undefined,
      active: true,
    };

    db.bans.unshift(newBan);
    writeDb(db);

    return NextResponse.json({ ban: newBan }, { status: 201 });
  } catch (err) {
    console.error('Error creating ban', err);
    return NextResponse.json({ error: 'Ошибка при добавлении в бан-лист' }, { status: 500 });
  }
}
