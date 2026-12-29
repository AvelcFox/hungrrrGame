import { NextResponse } from 'next/server';
import { readDb, writeDb } from '@/lib/db';
import { TimeoutRecord } from '@/lib/types';

export async function GET(request: Request) {
  const { searchParams } = new URL(request.url);
  const search = searchParams.get('search')?.toLowerCase();
  const statusFilter = searchParams.get('status'); // 'active' | 'expired'

  const db = readDb();
  const now = new Date().getTime();

  let list = db.timeouts.map((t) => {
    const isExpired = new Date(t.expiresAt).getTime() <= now;
    return {
      ...t,
      isExpired,
      effectiveActive: t.active && !isExpired,
    };
  });

  if (statusFilter === 'active') {
    list = list.filter((t) => t.effectiveActive);
  } else if (statusFilter === 'expired') {
    list = list.filter((t) => t.isExpired || !t.active);
  }

  if (search) {
    list = list.filter(
      (t) =>
        t.nickname.toLowerCase().includes(search) ||
        t.reason.toLowerCase().includes(search) ||
        (t.uuid && t.uuid.toLowerCase().includes(search))
    );
  }

  return NextResponse.json({ timeouts: list });
}

export async function POST(request: Request) {
  try {
    const body = await request.json();
    const { nickname, uuid, reason, durationHours, customExpiresAt, issuedBy } = body;

    if (!nickname || !nickname.trim()) {
      return NextResponse.json({ error: 'Укажите никнейм игрока' }, { status: 400 });
    }

    if (!reason || !reason.trim()) {
      return NextResponse.json({ error: 'Укажите причину ограничения' }, { status: 400 });
    }

    let expiresAt: string;
    if (customExpiresAt) {
      expiresAt = new Date(customExpiresAt).toISOString();
    } else {
      const hours = Number(durationHours) || 24;
      expiresAt = new Date(Date.now() + hours * 3600 * 1000).toISOString();
    }

    const db = readDb();
    const newTimeout: TimeoutRecord = {
      id: `timeout-${Date.now()}`,
      nickname: nickname.trim(),
      uuid: uuid?.trim() || undefined,
      reason: reason.trim(),
      issuedBy: issuedBy?.trim() || 'Судейская коллегия CGC',
      issuedAt: new Date().toISOString(),
      expiresAt,
      active: true,
    };

    db.timeouts.unshift(newTimeout);
    writeDb(db);

    return NextResponse.json({ timeout: newTimeout }, { status: 201 });
  } catch (err) {
    console.error('Error creating timeout', err);
    return NextResponse.json({ error: 'Ошибка при выдаче ограничения' }, { status: 500 });
  }
}
