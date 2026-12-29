import { NextResponse } from 'next/server';
import { checkPlayerRestriction } from '@/lib/db';

export async function GET(request: Request) {
  const { searchParams } = new URL(request.url);
  const nickname = searchParams.get('nickname');
  const targetDate = searchParams.get('targetDate') || undefined;

  if (!nickname) {
    return NextResponse.json({ error: 'Укажите никнейм' }, { status: 400 });
  }

  const result = checkPlayerRestriction(nickname, targetDate);
  return NextResponse.json(result);
}
