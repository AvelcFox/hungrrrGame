import { NextResponse } from 'next/server';
import { readDb, writeDb } from '@/lib/db';
import { Season } from '@/lib/types';

export async function GET() {
  const db = readDb();
  return NextResponse.json({ seasons: db.seasons });
}

export async function POST(request: Request) {
  try {
    const body = await request.json();
    const { name, description, startDate, endDate } = body;

    if (!name || !name.trim()) {
      return NextResponse.json({ error: 'Укажите название сезона' }, { status: 400 });
    }

    const db = readDb();
    const newSeason: Season = {
      id: `season-${Date.now()}`,
      name: name.trim(),
      description: description?.trim() || '',
      startDate: startDate || new Date().toISOString(),
      endDate: endDate || new Date(Date.now() + 60 * 86400000).toISOString(),
      status: 'active',
    };

    db.seasons.push(newSeason);
    writeDb(db);

    return NextResponse.json({ season: newSeason }, { status: 201 });
  } catch (err) {
    console.error('Error creating season', err);
    return NextResponse.json({ error: 'Ошибка сервера при создании сезона' }, { status: 500 });
  }
}
