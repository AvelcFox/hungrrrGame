package com.avelc.cgc.games.hungergames;

import com.avelc.cgc.core.api.GameModeDescriptor;

public class HungerGamesDescriptor extends GameModeDescriptor {
    public static final String ID = "hunger-games";

    public HungerGamesDescriptor() {
        super(ID, "Hunger Games", "Competitive team battle royale with leader mechanics and dynamic border collapse.", 2, 64);
    }
}
