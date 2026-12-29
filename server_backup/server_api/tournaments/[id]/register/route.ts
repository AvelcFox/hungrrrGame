import { NextResponse } from 'next/server';
import { readDb, writeDb, checkPlayerRestriction } from '@/lib/db';
import { TournamentApplication } from '@/lib/types';

export async function POST(
  request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id: tournamentId } = await params;

  try {
    const body = await request.json();
    const {
      type,
      teamName,
      captainNickname,
      captainDiscord,
      captainContact,
      members = [],
      substitutes = [],
      notes,
    } = body;

    const db = readDb();
    const tournament = db.tournaments.find((t) => t.id === tournamentId);

    if (!tournament) {
      return NextResponse.json({ error: 'Турнир не найден' }, { status: 404 });
    }

    if (tournament.status !== 'registration_open') {
      return NextResponse.json(
        { error: 'Регистрация на этот турнир в данный момент закрыта' },
        { status: 400 }
      );
    }

    if (!captainNickname || !captainNickname.trim()) {
      return NextResponse.json({ error: 'Укажите ник капитана / игрока' }, { status: 400 });
    }

    if (!captainDiscord || !captainDiscord.trim()) {
      return NextResponse.json({ error: 'Укажите Discord для связи и выдачи роли' }, { status: 400 });
    }

    const cleanCaptain = captainNickname.trim();
    const cleanTeamName = teamName?.trim() || cleanCaptain;
    const cleanMembers: string[] = members
      .map((m: string) => m.trim())
      .filter((m: string) => m.length > 0);
    const cleanSubstitutes: string[] = substitutes
      .map((s: string) => s.trim())
      .filter((s: string) => s.length > 0);

    // Собираем всех участников для проверки
    const allNicknames = [cleanCaptain, ...cleanMembers, ...cleanSubstitutes];

    // Проверяем дубликаты ников внутри одной заявки
    const lowerNicks = allNicknames.map((n) => n.toLowerCase());
    const uniqueNicks = new Set(lowerNicks);
    if (uniqueNicks.size !== lowerNicks.length) {
      return NextResponse.json(
        { error: 'Один и тот же ник указан несколько раз в составе заявки' },
        { status: 400 }
      );
    }

    // Проверяем каждого участника по бан-листу и листу ограничений (таймаутов)
    for (const nick of allNicknames) {
      const restriction = checkPlayerRestriction(nick, tournament.startDate);
      if (restriction.restricted) {
        return NextResponse.json(
          {
            error: `Заявка отклонена: Игрок «${nick}» не может участвовать! ${restriction.reason}`,
            restrictedPlayer: nick,
            restrictionType: restriction.type,
          },
          { status: 403 }
        );
      }
    }

    // Проверяем, не подавал ли уже этот капитан или игрок заявку на этот турнир
    const existingApp = db.applications.find((app) => {
      if (app.tournamentId !== tournamentId) return false;
      const appNicks = [app.captainNickname, ...app.members, ...app.substitutes].map((n) =>
        n.toLowerCase()
      );
      return lowerNicks.some((nick) => appNicks.includes(nick));
    });

    if (existingApp) {
      return NextResponse.json(
        {
          error:
            'Один из игроков уже зарегистрирован в другой заявке на этот турнир (статус: ' +
            existingApp.status +
            ')',
        },
        { status: 400 }
      );
    }

    // Проверяем соответствие размеру команды
    const requiredSize = tournament.teamSize;
    const currentMainSize = 1 + cleanMembers.length;

    if (tournament.format !== 'solo' && currentMainSize < requiredSize) {
      return NextResponse.json(
        {
          error: `Для формата «${tournament.format}» требуется ровно ${requiredSize} основных игрока (сейчас указано: ${currentMainSize})`,
        },
        { status: 400 }
      );
    }

    const newApp: TournamentApplication = {
      id: `app-${Date.now()}`,
      tournamentId,
      type: type || (tournament.format === 'solo' ? 'solo' : 'team'),
      teamName: cleanTeamName,
      captainNickname: cleanCaptain,
      captainDiscord: captainDiscord.trim(),
      captainContact: captainContact?.trim(),
      members: cleanMembers,
      substitutes: cleanSubstitutes,
      status: 'pending',
      submittedAt: new Date().toISOString(),
      notes: notes?.trim(),
    };

    db.applications.push(newApp);
    writeDb(db);

    return NextResponse.json(
      {
        message: 'Заявка успешно отправлена на рассмотрение судьям!',
        application: newApp,
      },
      { status: 201 }
    );
  } catch (err) {
    console.error('Error submitting application', err);
    return NextResponse.json({ error: 'Ошибка сервера при подаче заявки' }, { status: 500 });
  }
}
