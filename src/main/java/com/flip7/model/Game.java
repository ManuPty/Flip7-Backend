package com.flip7.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "games")
@Data
@NoArgsConstructor
public class Game {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Enumerated(EnumType.STRING)
    private GameStatus status = GameStatus.IN_PROGRESS;

    private int currentRound = 1;

    private String currentPlayerId;

    private String roundStartPlayerId;

    private int targetScore = 200;

    @OneToMany(mappedBy = "game", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("playerOrder ASC")
    private List<Player> players = new ArrayList<>();

    @Column(length = 3000)
    private String deckState;

    private int remainingCards = 0;

    private Integer lastDiscardedCardValue;

    @Enumerated(EnumType.STRING)
    private CardType lastDiscardedCardType;

    private String winnerId;

    private LocalDateTime createdAt = LocalDateTime.now();

    private String lastEffectType;
    private String lastEffectPlayerId;
    private String lastEffectPlayerName;
    private String lastEffectModifierType;


    public Player getCurrentPlayer() {
        if (currentPlayerId == null) return null;
        return players.stream()
                .filter(p -> p.getId().equals(currentPlayerId))
                .findFirst()
                .orElse(null);
    }

    public Player getWinnerPlayer() {
        if (winnerId == null) return null;
        return players.stream()
                .filter(p -> p.getId().equals(winnerId))
                .findFirst()
                .orElse(null);
    }

    public void setLastEffect(LastEffect effect) {
        if (effect == null) {
            lastEffectType = null;
            lastEffectPlayerId = null;
            lastEffectPlayerName = null;
            lastEffectModifierType = null;
        } else {
            lastEffectType = effect.getEffect();
            lastEffectPlayerId = effect.getPlayerId();
            lastEffectPlayerName = effect.getPlayerName();
            lastEffectModifierType = effect.getModifierType();
        }
    }

    public LastEffect getLastEffect() {
        if (lastEffectType == null) return null;
        return new LastEffect(lastEffectType, lastEffectPlayerId, lastEffectPlayerName, lastEffectModifierType);
    }

    public void clearLastEffect() {
        setLastEffect(null);
    }
}
