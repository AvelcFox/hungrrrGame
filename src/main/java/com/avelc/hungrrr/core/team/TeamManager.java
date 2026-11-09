package com.avelc.hungrrr.core.team;

import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.*;

public class TeamManager {
    private final MinecraftServer server;
    private final Map<String, GameTeam> teams = new LinkedHashMap<>();
    private final Map<UUID, String> playerToTeam = new HashMap<>();

    public TeamManager(MinecraftServer server) {
        this.server = server;
    }

    public void registerTeam(GameTeam team) {
        teams.put(team.getId().toLowerCase(Locale.ROOT), team);
    }

    public GameTeam getTeam(String id) {
        if (id == null) return null;
        return teams.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<GameTeam> getAllTeams() {
        return Collections.unmodifiableCollection(teams.values());
    }

    public GameTeam getPlayerTeam(UUID uuid) {
        String teamId = playerToTeam.get(uuid);
        return teamId != null ? teams.get(teamId) : null;
    }

    public GameTeam getPlayerTeam(ServerPlayerEntity player) {
        return getPlayerTeam(player.getUuid());
    }

    public boolean isLeader(UUID uuid) {
        GameTeam team = getPlayerTeam(uuid);
        return team != null && team.isLeader(uuid);
    }

    public boolean isLeader(ServerPlayerEntity player) {
        return isLeader(player.getUuid());
    }

    public void addPlayerToTeam(ServerPlayerEntity player, GameTeam team) {
        removePlayerFromTeam(player.getUuid());
        team.addMember(player.getUuid());
        playerToTeam.put(player.getUuid(), team.getId());
        syncPlayerScoreboardTeam(player);
    }

    public void removePlayerFromTeam(UUID uuid) {
        String currentTeamId = playerToTeam.remove(uuid);
        if (currentTeamId != null) {
            GameTeam currentTeam = teams.get(currentTeamId);
            if (currentTeam != null) {
                currentTeam.removeMember(uuid);
            }
        }
        if (server != null) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
            if (player != null) {
                removePlayerFromScoreboardTeam(player);
            }
        }
    }

    public void setTeamLeader(GameTeam team, ServerPlayerEntity leaderPlayer) {
        addPlayerToTeam(leaderPlayer, team);
        team.setLeaderUuid(leaderPlayer.getUuid());
        syncPlayerScoreboardTeam(leaderPlayer);
    }

    public void clearAllPlayers() {
        for (GameTeam team : teams.values()) {
            team.clearMembers();
        }
        playerToTeam.clear();
        clearScoreboardTeams();
    }

    public void autoSetupOnlinePlayers() {
        clearAllPlayers();
        List<ServerPlayerEntity> online = new ArrayList<>(server.getPlayerManager().getPlayerList());
        if (online.isEmpty()) return;

        Collections.shuffle(online);
        List<GameTeam> teamList = new ArrayList<>(teams.values());
        if (teamList.isEmpty()) return;

        for (int i = 0; i < online.size(); i++) {
            ServerPlayerEntity player = online.get(i);
            GameTeam team = teamList.get(i % teamList.size());
            addPlayerToTeam(player, team);

            // First player allocated to each team is designated Leader
            if (!team.hasLeader()) {
                team.setLeaderUuid(player.getUuid());
            }
            syncPlayerScoreboardTeam(player);
        }
    }

    public void syncAllScoreboardTeams() {
        if (server == null) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            syncPlayerScoreboardTeam(player);
        }
    }

    public void syncPlayerScoreboardTeam(ServerPlayerEntity player) {
        if (server == null) return;
        Scoreboard scoreboard = server.getScoreboard();
        GameTeam gameTeam = getPlayerTeam(player);

        if (gameTeam == null) {
            removePlayerFromScoreboardTeam(player);
            return;
        }

        boolean leader = gameTeam.isLeader(player.getUuid());
        String sbTeamName = "hg_" + gameTeam.getId() + (leader ? "_l" : "_m");
        Team sbTeam = scoreboard.getTeam(sbTeamName);
        if (sbTeam == null) {
            sbTeam = scoreboard.addTeam(sbTeamName);
        }

        sbTeam.setColor(gameTeam.getColor());
        sbTeam.setDisplayName(Text.literal(gameTeam.getDisplayName()));
        sbTeam.setFriendlyFireAllowed(false);
        sbTeam.setCollisionRule(AbstractTeam.CollisionRule.ALWAYS);

        if (leader) {
            sbTeam.setPrefix(Text.literal("[L] ").formatted(gameTeam.getColor(), Formatting.BOLD));
        } else {
            sbTeam.setPrefix(Text.literal("").formatted(gameTeam.getColor()));
        }

        scoreboard.addScoreHolderToTeam(player.getNameForScoreboard(), sbTeam);
    }

    private void removePlayerFromScoreboardTeam(ServerPlayerEntity player) {
        if (server == null) return;
        Scoreboard scoreboard = server.getScoreboard();
        Team existing = scoreboard.getScoreHolderTeam(player.getNameForScoreboard());
        if (existing != null && existing.getName().startsWith("hg_")) {
            scoreboard.removeScoreHolderFromTeam(player.getNameForScoreboard(), existing);
        }
    }

    private void clearScoreboardTeams() {
        if (server == null) return;
        Scoreboard scoreboard = server.getScoreboard();
        List<Team> toRemove = new ArrayList<>();
        for (Team team : scoreboard.getTeams()) {
            if (team.getName().startsWith("hg_")) {
                toRemove.add(team);
            }
        }
        for (Team team : toRemove) {
            scoreboard.removeTeam(team);
        }
    }
}
