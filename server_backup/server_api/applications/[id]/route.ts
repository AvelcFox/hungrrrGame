import { NextResponse } from 'next/server';
import { readDb, writeDb } from '@/lib/db';

export async function PATCH(
  request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  try {
    const body = await request.json();
    const { status, rejectReason } = body;

    const db = readDb();
    const index = db.applications.findIndex((a) => a.id === id);

    if (index === -1) {
      return NextResponse.json({ error: 'Заявка не найдена' }, { status: 404 });
    }

    if (status && !['pending', 'approved', 'rejected'].includes(status)) {
      return NextResponse.json({ error: 'Неверный статус заявки' }, { status: 400 });
    }

    db.applications[index] = {
      ...db.applications[index],
      status: status ?? db.applications[index].status,
      rejectReason: status === 'rejected' ? (rejectReason || 'Отклонено администратором') : undefined,
    };

    writeDb(db);
    return NextResponse.json({ application: db.applications[index] });
  } catch (err) {
    console.error('Error updating application', err);
    return NextResponse.json({ error: 'Ошибка обновления заявки' }, { status: 500 });
  }
}

export async function DELETE(
  _request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  const db = readDb();
  const exists = db.applications.some((a) => a.id === id);

  if (!exists) {
    return NextResponse.json({ error: 'Заявка не найдена' }, { status: 404 });
  }

  db.applications = db.applications.filter((a) => a.id !== id);
  writeDb(db);

  return NextResponse.json({ success: true });
}
