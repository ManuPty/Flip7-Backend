package com.flip7.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Transient effect produced by the last card action.
 * Stored as columns on Game — cleared on next action.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LastEffect {

    /** e.g. "FREEZE", "FLIP_THREE", "SECOND_CHANCE", "BUST", "MODIFIER" */
    private String effect;

    private String playerId;
    private String playerName;

    private String modifierType;

    public static LastEffect bust(String playerId, String playerName) {
        return new LastEffect("BUST", playerId, playerName, null);
    }

    public static LastEffect freeze(String playerId, String playerName) {
        return new LastEffect("FREEZE", playerId, playerName, null);
    }

    public static LastEffect flipThree(String playerId, String playerName) {
        return new LastEffect("FLIP_THREE", playerId, playerName, null);
    }

    public static LastEffect secondChance(String playerId, String playerName) {
        return new LastEffect("SECOND_CHANCE", playerId, playerName, null);
    }

    public static LastEffect modifier(String playerId, String playerName, String modifierType) {
        return new LastEffect("MODIFIER", playerId, playerName, modifierType);
    }
}
