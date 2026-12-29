import { NextResponse } from 'next/server';
import { readDb } from '@/lib/db';

export async function GET() {
  const db = readDb();
  const now = Date.now();

  const activeTournaments = db.tournaments.filter(
    (t) => t.status === 'registration_open' || t.status === 'in_progress'
  ).length;

  const activeBans = db.bans.filter((b) => b.active).length;

  const activeTimeouts = db.timeouts.filter((t) => {
    return t.active && new Date(t.expiresAt).getTime() > now;
  }).length;

  const totalApplications = db.applications.length;
  const pendingApplications = db.applications.filter((a) => a.status === 'pending').length;
  const approvedApplications = db.applications.filter((a) => a.status === 'approved').length;

  return NextResponse.json({
    totalTournaments: db.tournaments.length,
    activeTournaments,
    totalSeasons: db.seasons.length,
    totalApplications,
    pendingApplications,
    approvedApplications,
    activeBans,
    activeTimeouts,
  });
}
