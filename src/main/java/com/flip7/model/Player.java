package com.flip7.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "players")
@Data
@NoArgsConstructor
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    private int totalScore = 0;
    private int roundScore = 0;

    @Enumerated(EnumType.STRING)
    private PlayerStatus status = PlayerStatus.PLAYING;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "player_cards", joinColumns = @JoinColumn(name = "player_id"))
    private List<Card> cards = new ArrayList<>();

    @Column(name = "player_order")
    private int playerOrder = 0;

    private boolean hasSecondChance = false;

    private boolean bot = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    public Player(String name, Game game) {
        this.name = name;
        this.game = game;
        this.cards = new ArrayList<>();
        this.status = PlayerStatus.PLAYING;
        this.hasSecondChance = false;
        this.bot = false;
    }

    public Player(String name, Game game, boolean bot) {
        this(name, game);
        this.bot = bot;
    }

    public boolean hasCard(int value) {
        return cards.stream()
                .filter(c -> c.getType() == CardType.NUMERIC)
                .anyMatch(c -> c.getValue() == value);
    }


    public void receiveCard(Card card) {
        cards.add(card);
        recalculateRoundScore();
    }


    public void recalculateRoundScore() {
        int numericSum = cards.stream()
                .filter(Card::isNumeric)
                .mapToInt(Card::getValue)
                .sum();

        long mult2Count = cards.stream()
                .filter(c -> c.getType() == CardType.MODIFIER_MULT_2)
                .count();

        int addSum = cards.stream()
                .filter(c -> c.getType() == CardType.MODIFIER_ADD_2 || c.getType() == CardType.MODIFIER_ADD_4)
                .mapToInt(Card::getValue)
                .sum();

        int multiplier = (int) Math.pow(2, mult2Count);
        roundScore = numericSum * multiplier + addSum;
    }

    public long numericCardCount() {
        return cards.stream().filter(Card::isNumeric).count();
    }

    public void resetForNewRound() {
        cards.clear();
        roundScore = 0;
        status = PlayerStatus.PLAYING;
        hasSecondChance = false;
    }

    public void eliminate() {
        cards.clear();
        roundScore = 0;
        status = PlayerStatus.ELIMINATED;
    }
}