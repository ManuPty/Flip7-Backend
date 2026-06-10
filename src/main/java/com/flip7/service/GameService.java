package com.flip7.service;

import com.flip7.exception.GameNotFoundException;
import com.flip7.exception.InvalidActionException;
import com.flip7.model.*;
import com.flip7.repository.GameRepository;
import com.flip7.repository.RoundScoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
@RequiredArgsConstructor
public class GameService {

    static final int TARGET_SCORE = 200;
    static final int FLIP7_BONUS = 15;
    static final int FLIP7_CARD_COUNT = 7;
    static final int MIN_PLAYERS = 4;

    private final GameRepository gameRepository;
    private final RoundScoreRepository roundScoreRepository;
    private final DeckService deckService;
    private final BotStrategy botStrategy;


    @Transactional
    public Game createGame(List<String> playerNames) {
        if (playerNames == null || playerNames.size() < MIN_PLAYERS) {
            throw new InvalidActionException("A game requires at least " + MIN_PLAYERS + " players.");
        }

        Game game = new Game();
        game.setDeckState(deckService.buildShuffledDeck());
        game.setRemainingCards(deckService.remainingCards(game.getDeckState()));

        for (int i = 0; i < playerNames.size(); i++) {
            String raw = playerNames.get(i).trim();
            boolean isBot = raw.startsWith("BOT:");
            String name = isBot ? raw.substring(4).trim() : raw;
            Player player = new Player(name, game, isBot);
            player.setPlayerOrder(i);
            game.getPlayers().add(player);
        }
        Game saved = gameRepository.save(game);
        String firstPlayerId = saved.getPlayers().get(0).getId();
        saved.setCurrentPlayerId(firstPlayerId);
        saved.setRoundStartPlayerId(firstPlayerId);

        return runBotTurnsIfNeeded(saved);
    }


    @Transactional(readOnly = true)
    public Game getGame(String gameId) {
        return gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));
    }



    @Transactional
    public Game drawCard(String gameId) {
        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));
        validateGameInProgress(game);

        Player player = resolveCurrentHumanPlayer(game);
        game.clearLastEffect();

        processDrawForPlayer(game, player);

        checkAndFinalizeRoundIfNeeded(game);

        return runBotTurnsIfNeeded(game);
    }


    @Transactional
    public Game stand(String gameId) {
        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));
        validateGameInProgress(game);

        Player player = resolveCurrentHumanPlayer(game);

        if (player.getCards().isEmpty()) {
            throw new InvalidActionException("You must draw at least one card before standing.");
        }

        game.clearLastEffect();
        player.setStatus(PlayerStatus.STANDING);
        advanceTurn(game);
        checkAndFinalizeRoundIfNeeded(game);

        return runBotTurnsIfNeeded(game);
    }


    private Game runBotTurnsIfNeeded(Game game) {
        if (game.getStatus() == GameStatus.FINISHED) {
            return gameRepository.save(game);
        }


        int safetyLimit = 500;

        while (safetyLimit-- > 0) {
            Player current = game.getCurrentPlayer();

            if (current == null || !current.isBot()) break;


            if (current.getStatus() != PlayerStatus.PLAYING) {
                advanceTurn(game);
                checkAndFinalizeRoundIfNeeded(game);
                if (game.getStatus() == GameStatus.FINISHED) break;
                continue;
            }

            game.clearLastEffect();

            if (botStrategy.shouldDraw(current)) {
                processDrawForPlayer(game, current);
                checkAndFinalizeRoundIfNeeded(game);
            } else {

                current.setStatus(PlayerStatus.STANDING);
                advanceTurn(game);
                checkAndFinalizeRoundIfNeeded(game);
            }

            if (game.getStatus() == GameStatus.FINISHED) break;
        }


        return gameRepository.save(game);
    }



    private void processDrawForPlayer(Game game, Player player) {
        DeckService.DrawResult result = deckService.drawCard(game.getDeckState());
        Card drawn = result.card();
        game.setDeckState(result.newDeckState());
        game.setRemainingCards(result.remainingCards());
        game.setLastDiscardedCardValue(drawn.getValue());
        game.setLastDiscardedCardType(drawn.getType());

        resolveCard(game, player, drawn);
    }

    private void resolveCard(Game game, Player player, Card drawn) {
        switch (drawn.getType()) {
            case NUMERIC -> resolveNumeric(game, player, drawn);
            case FREEZE -> resolveFreeze(game, player);
            case FLIP_THREE -> resolveFlipThree(game, player);
            case SECOND_CHANCE -> resolveSecondChance(game, player);
            case MODIFIER_ADD_2, MODIFIER_ADD_4, MODIFIER_MULT_2 -> resolveModifier(game, player, drawn);
        }
    }

    private void resolveNumeric(Game game, Player player, Card drawn) {
        if (player.hasCard(drawn.getValue())) {
            if (player.isHasSecondChance()) {
                player.setHasSecondChance(false);
            } else {
                player.eliminate();
                game.setLastEffect(LastEffect.bust(player.getId(), player.getName()));
                advanceTurn(game);
            }
        } else {
            player.receiveCard(drawn);

            if (player.numericCardCount() >= FLIP7_CARD_COUNT) {
                player.setStatus(PlayerStatus.STANDING);
                advanceTurn(game);
            }

        }
    }

    private void resolveFreeze(Game game, Player player) {
        player.setStatus(PlayerStatus.STANDING);
        game.setLastEffect(LastEffect.freeze(player.getId(), player.getName()));
        advanceTurn(game);
    }


    private void resolveFlipThree(Game game, Player player) {
        game.setLastEffect(LastEffect.flipThree(player.getId(), player.getName()));

        for (int i = 0; i < 2; i++) {
            if (player.getStatus() != PlayerStatus.PLAYING) break;

            DeckService.DrawResult result = deckService.drawCard(game.getDeckState());
            Card extra = result.card();
            game.setDeckState(result.newDeckState());
            game.setRemainingCards(result.remainingCards());
            game.setLastDiscardedCardValue(extra.getValue());
            game.setLastDiscardedCardType(extra.getType());

            resolveCard(game, player, extra);
        }

        if (player.getStatus() == PlayerStatus.PLAYING) {
            advanceTurn(game);
        }
    }

    private void resolveSecondChance(Game game, Player player) {
        if (!player.isHasSecondChance()) {
            player.setHasSecondChance(true);
            game.setLastEffect(LastEffect.secondChance(player.getId(), player.getName()));
        }
    }

    private void resolveModifier(Game game, Player player, Card drawn) {
        player.receiveCard(drawn);
        game.setLastEffect(LastEffect.modifier(player.getId(), player.getName(), drawn.getType().name()));

        if (player.getCards().size() >= FLIP7_CARD_COUNT) {
            player.setStatus(PlayerStatus.STANDING);
            advanceTurn(game);
        }
    }


    private void advanceTurn(Game game) {
        List<Player> players = game.getPlayers();
        int currentIndex = indexOfPlayer(players, game.getCurrentPlayerId());

        for (int i = 1; i <= players.size(); i++) {
            Player candidate = players.get((currentIndex + i) % players.size());
            if (candidate.getStatus() == PlayerStatus.PLAYING) {
                game.setCurrentPlayerId(candidate.getId());
                return;
            }
        }
    }

    private void checkAndFinalizeRoundIfNeeded(Game game) {
        boolean noOnePlaying = game.getPlayers().stream()
                .noneMatch(p -> p.getStatus() == PlayerStatus.PLAYING);
        if (noOnePlaying) finalizeRound(game);
    }

    private void finalizeRound(Game game) {
        int round = game.getCurrentRound();

        for (Player player : game.getPlayers()) {
            if (player.getStatus() != PlayerStatus.ELIMINATED) {
                int bonus = (player.numericCardCount() >= FLIP7_CARD_COUNT) ? FLIP7_BONUS : 0;
                int earned = player.getRoundScore() + bonus;
                player.setTotalScore(player.getTotalScore() + earned);
            }
            roundScoreRepository.save(new RoundScore(
                    game.getId(), player.getId(), player.getName(),
                    round, player.getRoundScore()
            ));
        }

        Player winner = game.getPlayers().stream()
                .filter(p -> p.getTotalScore() >= TARGET_SCORE)
                .reduce(null, (best, p) ->
                        (best == null || p.getTotalScore() > best.getTotalScore()) ? p : best);

        if (winner != null) {
            game.setStatus(GameStatus.FINISHED);
            game.setWinnerId(winner.getId());
            return;
        }

        startNewRound(game);
    }

    private void startNewRound(Game game) {
        game.setCurrentRound(game.getCurrentRound() + 1);
        game.getPlayers().forEach(Player::resetForNewRound);

        List<Player> players = game.getPlayers();
        int prevStartIndex = indexOfPlayer(players, game.getRoundStartPlayerId());
        int nextStartIndex = (prevStartIndex + 1) % players.size();
        String nextStartId = players.get(nextStartIndex).getId();

        game.setRoundStartPlayerId(nextStartId);
        game.setCurrentPlayerId(nextStartId);

        if (game.getRemainingCards() == 0) {
            game.setDeckState(deckService.buildShuffledDeck());
            game.setRemainingCards(deckService.remainingCards(game.getDeckState()));
        }
    }


    @Transactional(readOnly = true)
    public List<RoundScore> getHistory(String gameId) {
        if (!gameRepository.existsById(gameId)) throw new GameNotFoundException(gameId);
        return roundScoreRepository.findByGameIdOrderByRoundNumberAscPlayerNameAsc(gameId);
    }

    @Transactional(readOnly = true)
    public List<Game> getAllGames() {
        return gameRepository.findAllByOrderByCreatedAtDesc();
    }


    private Player resolveCurrentHumanPlayer(Game game) {
        Player player = game.getCurrentPlayer();
        if (player == null) throw new InvalidActionException("No current player found.");
        if (player.isBot()) throw new InvalidActionException("It is a bot player's turn.");
        if (player.getStatus() != PlayerStatus.PLAYING) {
            throw new InvalidActionException("It is not your turn or you are no longer active.");
        }
        return player;
    }

    private void validateGameInProgress(Game game) {
        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new InvalidActionException("This game has already finished.");
        }
    }

    private int indexOfPlayer(List<Player> players, String playerId) {
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).getId().equals(playerId)) return i;
        }
        return 0;
    }
}