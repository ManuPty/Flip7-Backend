package com.flip7.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "round_scores")
@Data
@NoArgsConstructor
public class RoundScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String gameId;

    @Column(nullable = false)
    private String playerId;

    @Column(nullable = false)
    private String playerName;

    @Column(nullable = false)
    private int roundNumber;

    @Column(nullable = false)
    private int score;

    public RoundScore(String gameId, String playerId, String playerName, int roundNumber, int score) {
        this.gameId = gameId;
        this.playerId = playerId;
        this.playerName = playerName;
        this.roundNumber = roundNumber;
        this.score = score;
    }
}
