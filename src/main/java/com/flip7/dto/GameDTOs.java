package com.flip7.dto;

import com.flip7.model.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class GameDTOs {


    @Data
    public static class CreateGameRequest {
        @NotEmpty(message = "playerNames must not be empty")
        @Size(min = 4, message = "A game requires at least 4 players")
        private List<String> playerNames;
    }


    @Data
    public static class CardDTO {
        private int value;
        private String type;

        public static CardDTO from(Card card) {
            CardDTO dto = new CardDTO();
            dto.value = card.getValue();
            dto.type = card.getType().name();
            return dto;
        }
    }


    @Data
    public static class PlayerDTO {
        private String id;
        private String name;
        private int totalScore;
        private int roundScore;
        private String status;
        private List<CardDTO> cards;
        private boolean hasSecondChance;
        private boolean bot;

        public static PlayerDTO from(Player player) {
            PlayerDTO dto = new PlayerDTO();
            dto.id = player.getId();
            dto.name = player.getName();
            dto.totalScore = player.getTotalScore();
            dto.roundScore = player.getRoundScore();
            dto.status = player.getStatus().name();
            dto.cards = player.getCards().stream().map(CardDTO::from).toList();
            dto.hasSecondChance = player.isHasSecondChance();
            dto.bot = player.isBot();
            return dto;
        }
    }


    @Data
    public static class WinnerDTO {
        private String id;
        private String name;
        private int totalScore;

        public static WinnerDTO from(Player player) {
            if (player == null) return null;
            WinnerDTO dto = new WinnerDTO();
            dto.id = player.getId();
            dto.name = player.getName();
            dto.totalScore = player.getTotalScore();
            return dto;
        }
    }


    @Data
    public static class LastEffectDTO {
        private String effect;
        private String playerId;
        private String playerName;
        private String modifierType;

        public static LastEffectDTO from(LastEffect effect) {
            if (effect == null) return null;
            LastEffectDTO dto = new LastEffectDTO();
            dto.effect = effect.getEffect();
            dto.playerId = effect.getPlayerId();
            dto.playerName = effect.getPlayerName();
            dto.modifierType = effect.getModifierType();
            return dto;
        }
    }


    @Data
    public static class GameDTO {
        private String id;
        private String status;
        private int currentRound;
        private String currentPlayerId;
        private int targetScore;
        private int remainingCards;
        private CardDTO lastDiscardedCard;
        private LastEffectDTO lastEffect;
        private WinnerDTO winner;
        private List<PlayerDTO> players;

        public static GameDTO from(Game game) {
            GameDTO dto = new GameDTO();
            dto.id = game.getId();
            dto.status = game.getStatus().name();
            dto.currentRound = game.getCurrentRound();
            dto.currentPlayerId = game.getCurrentPlayerId();
            dto.targetScore = game.getTargetScore();
            dto.remainingCards = game.getRemainingCards();

            if (game.getLastDiscardedCardValue() != null) {
                dto.lastDiscardedCard = CardDTO.from(
                        new Card(game.getLastDiscardedCardValue(), game.getLastDiscardedCardType())
                );
            }

            dto.lastEffect = LastEffectDTO.from(game.getLastEffect());
            dto.winner = WinnerDTO.from(game.getWinnerPlayer());
            dto.players = game.getPlayers().stream().map(PlayerDTO::from).toList();
            return dto;
        }
    }


    @Data
    public static class RoundScoreDTO {
        private int round;
        private String playerId;
        private String playerName;
        private int score;

        public static RoundScoreDTO from(RoundScore rs) {
            RoundScoreDTO dto = new RoundScoreDTO();
            dto.round = rs.getRoundNumber();
            dto.playerId = rs.getPlayerId();
            dto.playerName = rs.getPlayerName();
            dto.score = rs.getScore();
            return dto;
        }
    }


    @Data
    public static class RoundDetailDTO {
        private int round;
        private String label;
        private String riskState;
        private Map<String, Integer> scores;
    }

    @Data
    public static class GameHistoryDTO {
        private String id;
        private String date;
        private int roundsPlayed;
        private int totalPoints;
        private int maxRiskPct;
        private int averageScore;
        private String outcome;
        private String winnerName;
        private List<PlayerSummaryDTO> players;
        private List<RoundDetailDTO> rounds;

        public static GameHistoryDTO from(Game game, List<RoundScore> scores) {
            GameHistoryDTO dto = new GameHistoryDTO();
            dto.id = game.getId();
            dto.date = game.getCreatedAt() != null
                    ? game.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                    : null;
            dto.roundsPlayed = game.getCurrentRound();


            dto.outcome = game.getStatus() == GameStatus.FINISHED ? "VICTORY" : "IN_PROGRESS";

            Player winner = game.getWinnerPlayer();
            if (winner != null) {
                dto.winnerName = winner.getName();
                dto.totalPoints = winner.getTotalScore();
            } else {
                dto.totalPoints = game.getPlayers().stream()
                        .mapToInt(Player::getTotalScore).max().orElse(0);
            }

            dto.players = game.getPlayers().stream()
                    .map(p -> new PlayerSummaryDTO(p.getId(), p.getName(), p.getTotalScore(), p.isBot()))
                    .toList();

            Map<Integer, List<RoundScore>> byRound = scores.stream()
                    .collect(Collectors.groupingBy(RoundScore::getRoundNumber));


            String p0Id = game.getPlayers().stream()
                    .filter(p -> !p.isBot())
                    .map(Player::getId)
                    .findFirst()
                    .orElse(game.getPlayers().isEmpty() ? null : game.getPlayers().get(0).getId());

            List<RoundDetailDTO> roundList = new java.util.ArrayList<>();
            int totalRoundScore = 0;
            int maxRisk = 0;

            for (int r = 1; r <= game.getCurrentRound(); r++) {
                List<RoundScore> roundScores = byRound.getOrDefault(r, List.of());
                RoundDetailDTO rd = new RoundDetailDTO();
                rd.round = r;
                rd.label = "Round " + r;

                Map<String, Integer> scoreMap = new java.util.HashMap<>();
                int p0Score = 0;
                boolean anyBust = false;

                for (RoundScore rs : roundScores) {
                    if (rs.getPlayerId().equals(p0Id)) {
                        p0Score = rs.getScore();
                        scoreMap.put("p0", p0Score);
                    }
                }
                scoreMap.putIfAbsent("p0", 0);

                p0Score = scoreMap.get("p0");
                if (p0Score == 0) {
                    rd.riskState = "BUST";
                    anyBust = true;
                } else {
                    rd.riskState = "SAFE";
                }

                totalRoundScore += p0Score;

                int roundRisk = anyBust ? 100 : Math.min(80, (r * 10));
                if (roundRisk > maxRisk) maxRisk = roundRisk;

                rd.scores = scoreMap;
                roundList.add(rd);
            }

            dto.rounds = roundList;
            dto.maxRiskPct = maxRisk;
            dto.averageScore = roundList.isEmpty() ? 0 : totalRoundScore / roundList.size();

            return dto;
        }
    }

    @Data
    public static class GameSummaryDTO {
        private String id;
        private String date;
        private String outcome;
        private int totalPoints;
        private String winnerName;
        private int roundsPlayed;

        public static GameSummaryDTO from(Game game) {
            GameSummaryDTO dto = new GameSummaryDTO();
            dto.id = game.getId();
            dto.date = game.getCreatedAt() != null
                    ? game.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                    : null;
            dto.outcome = game.getStatus() == GameStatus.FINISHED ? "VICTORY" : "IN_PROGRESS";
            dto.roundsPlayed = game.getCurrentRound();

            Player winner = game.getWinnerPlayer();
            if (winner != null) {
                dto.winnerName = winner.getName();
                dto.totalPoints = winner.getTotalScore();
            } else {
                dto.totalPoints = game.getPlayers().stream()
                        .mapToInt(Player::getTotalScore).max().orElse(0);
            }
            return dto;
        }
    }

    @Data
    public static class PlayerSummaryDTO {
        private String id;
        private String name;
        private int totalScore;
        private boolean bot;

        public PlayerSummaryDTO(String id, String name, int totalScore, boolean bot) {
            this.id = id;
            this.name = name;
            this.totalScore = totalScore;
            this.bot = bot;
        }
    }


    @Data
    public static class ErrorResponse {
        private String message;

        public ErrorResponse(String message) {
            this.message = message;
        }
    }
}
