package com.avelc.mcfeast.core.team;

import com.avelc.mcfeast.core.arena.SpawnPoint;
import net.minecraft.util.Formatting;

import java.util.*;

public class GameTeam {
    private final String id;
    private String displayName;
    private Formatting color;
    private UUID leaderUuid;
    private final Set<UUID> memberUuids = new HashSet<>();
    private final List<SpawnPoint> spawns = new ArrayList<>();
    private boolean eliminated = false;

    public GameTeam(String id, String displayName, Formatting color) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.displayName = displayName;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Formatting getColor() {
        return color;
    }

    public void setColor(Formatting color) {
        this.color = color;
    }

    public UUID getLeaderUuid() {
        return leaderUuid;
    }

    public void setLeaderUuid(UUID leaderUuid) {
        this.leaderUuid = leaderUuid;
        if (leaderUuid != null) {
            this.memberUuids.add(leaderUuid);
        }
    }

    public boolean hasLeader() {
        return leaderUuid != null;
    }

    public boolean isLeader(UUID uuid) {
        return uuid != null && uuid.equals(leaderUuid);
    }

    public Set<UUID> getMemberUuids() {
        return Collections.unmodifiableSet(memberUuids);
    }

    public void addMember(UUID uuid) {
        this.memberUuids.add(uuid);
    }

    public void removeMember(UUID uuid) {
        this.memberUuids.remove(uuid);
        if (uuid.equals(leaderUuid)) {
            leaderUuid = null;
        }
    }

    public boolean contains(UUID uuid) {
        return memberUuids.contains(uuid);
    }

    public List<SpawnPoint> getSpawns() {
        return spawns;
    }

    public void setSpawn(int slot, SpawnPoint spawnPoint) {
        while (spawns.size() <= slot) {
            spawns.add(null);
        }
        spawns.set(slot, spawnPoint);
    }

    public SpawnPoint getSpawn(int slot) {
        if (slot >= 0 && slot < spawns.size()) {
            SpawnPoint sp = spawns.get(slot);
            if (sp != null) return sp;
        }
        return spawns.isEmpty() ? null : spawns.get(0);
    }

    public boolean isEliminated() {
        return eliminated;
    }

    public void setEliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public void clearMembers() {
        memberUuids.clear();
        leaderUuid = null;
        eliminated = false;
    }
}
