import { NextResponse } from 'next/server';
import { readDb, writeDb } from '@/lib/db';

export async function PATCH(
  request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  try {
    const body = await request.json();
    const db = readDb();
    const index = db.bans.findIndex((b) => b.id === id);

    if (index === -1) {
      return NextResponse.json({ error: 'Запись бана не найдена' }, { status: 404 });
    }

    db.bans[index] = {
      ...db.bans[index],
      ...body,
    };

    writeDb(db);
    return NextResponse.json({ ban: db.bans[index] });
  } catch (err) {
    console.error('Error updating ban', err);
    return NextResponse.json({ error: 'Ошибка обновления бана' }, { status: 500 });
  }
}

export async function DELETE(
  _request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  const db = readDb();
  const exists = db.bans.some((b) => b.id === id);

  if (!exists) {
    return NextResponse.json({ error: 'Запись бана не найдена' }, { status: 404 });
  }

  db.bans = db.bans.filter((b) => b.id !== id);
  writeDb(db);

  return NextResponse.json({ success: true });
}
