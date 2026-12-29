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
    const index = db.timeouts.findIndex((t) => t.id === id);

    if (index === -1) {
      return NextResponse.json({ error: 'Запись ограничения не найдена' }, { status: 404 });
    }

    db.timeouts[index] = {
      ...db.timeouts[index],
      ...body,
    };

    writeDb(db);
    return NextResponse.json({ timeout: db.timeouts[index] });
  } catch (err) {
    console.error('Error updating timeout', err);
    return NextResponse.json({ error: 'Ошибка обновления ограничения' }, { status: 500 });
  }
}

export async function DELETE(
  _request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  const db = readDb();
  const exists = db.timeouts.some((t) => t.id === id);

  if (!exists) {
    return NextResponse.json({ error: 'Запись ограничения не найдена' }, { status: 404 });
  }

  db.timeouts = db.timeouts.filter((t) => t.id !== id);
  writeDb(db);

  return NextResponse.json({ success: true });
}
