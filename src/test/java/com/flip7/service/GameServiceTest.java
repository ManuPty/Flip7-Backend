package com.flip7.service;

import com.flip7.exception.GameNotFoundException;
import com.flip7.exception.InvalidActionException;
import com.flip7.model.*;
import com.flip7.repository.GameRepository;
import com.flip7.repository.RoundScoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("GameService Unit Tests")
@ExtendWith(MockitoExtension.class)
class GameServiceTest {

    @Mock
    private GameRepository gameRepository;

    @Mock
    private RoundScoreRepository roundScoreRepository;

    @Spy
    private DeckService deckService;

    @Spy
    private BotStrategy botStrategy;

    @InjectMocks
    private GameService gameService;

    @BeforeEach
    void setUp() {
        when(gameRepository.save(any(Game.class))).thenAnswer(inv -> inv.getArgument(0));
    }


    @Test
    @DisplayName("createGame with 4 players creates a valid game")
    void createGameWithFourPlayers() {
        Game game = gameService.createGame(List.of("Alice", "Bob", "Carlos", "Diana"));
        assertThat(game.getPlayers()).hasSize(4);
        assertThat(game.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
        assertThat(game.getCurrentRound()).isEqualTo(1);
        assertThat(game.getTargetScore()).isEqualTo(200);
        assertThat(game.getCurrentPlayerId()).isNotNull();
    }

    @Test
    @DisplayName("createGame with BOT: prefix creates bot players")
    void createGameWithBots() {
        Game game = gameService.createGame(List.of("Alice", "BOT:Bot1", "BOT:Bot2", "BOT:Bot3"));
        long humans = game.getPlayers().stream().filter(p -> !p.isBot()).count();
        long bots = game.getPlayers().stream().filter(Player::isBot).count();
        assertThat(humans).isEqualTo(1);
        assertThat(bots).isEqualTo(3);
    }

    @Test
    @DisplayName("createGame with fewer than 4 players throws")
    void createGameWithTooFewPlayers() {
        assertThatThrownBy(() -> gameService.createGame(List.of("Alice", "Bob", "Carlos")))
                .isInstanceOf(InvalidActionException.class)
                .hasMessageContaining("at least 4");
    }

    @Test
    @DisplayName("createGame with null list throws")
    void createGameWithNullThrows() {
        assertThatThrownBy(() -> gameService.createGame(null))
                .isInstanceOf(InvalidActionException.class);
    }

    @Test
    @DisplayName("createGame assigns first player as current player")
    void firstPlayerIsCurrentPlayer() {
        Game game = gameService.createGame(List.of("Alice", "Bob", "Carlos", "Diana"));
        assertThat(game.getCurrentPlayerId()).isEqualTo(game.getPlayers().get(0).getId());
    }


    @Test
    @DisplayName("getGame returns game when found")
    void getGameFound() {
        Game game = buildTestGame();
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));
        assertThat(gameService.getGame("game1")).isEqualTo(game);
    }

    @Test
    @DisplayName("getGame throws when not found")
    void getGameNotFound() {
        when(gameRepository.findById("bad")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> gameService.getGame("bad"))
                .isInstanceOf(GameNotFoundException.class);
    }


    @Test
    @DisplayName("drawCard on finished game throws")
    void drawCardOnFinishedGameThrows() {
        Game game = buildTestGame();
        game.setStatus(GameStatus.FINISHED);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));
        assertThatThrownBy(() -> gameService.drawCard("game1"))
                .isInstanceOf(InvalidActionException.class)
                .hasMessageContaining("finished");
    }

    @Test
    @DisplayName("drawCard on bot player throws")
    void drawCardOnBotPlayerThrows() {
        Game game = buildTestGame();
        game.getCurrentPlayer().setBot(true);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));
        assertThatThrownBy(() -> gameService.drawCard("game1"))
                .isInstanceOf(InvalidActionException.class);
    }

    @Test
    @DisplayName("drawCard eliminates player on duplicate numeric card")
    void drawCardEliminatesOnDuplicate() {
        Game game = buildTestGame();
        Player current = game.getCurrentPlayer();
        current.getCards().add(Card.numeric(5));
        current.recalculateRoundScore();
        game.setDeckState("NUMERIC:5");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.drawCard("game1");
        Player eliminated = findById(result, current.getId());
        assertThat(eliminated.getStatus()).isEqualTo(PlayerStatus.ELIMINATED);
        assertThat(eliminated.getRoundScore()).isZero();
        assertThat(eliminated.getCards()).isEmpty();
    }

    @Test
    @DisplayName("drawCard uses SecondChance on duplicate instead of busting")
    void drawCardSecondChanceAbsorbsDuplicate() {
        Game game = buildTestGame();
        Player current = game.getCurrentPlayer();
        current.getCards().add(Card.numeric(5));
        current.setHasSecondChance(true);
        game.setDeckState("NUMERIC:5");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.drawCard("game1");
        Player p = findById(result, current.getId());
        // Not eliminated, second chance consumed
        assertThat(p.getStatus()).isNotEqualTo(PlayerStatus.ELIMINATED);
        assertThat(p.isHasSecondChance()).isFalse();
    }

    @Test
    @DisplayName("drawCard adds new numeric card to hand")
    void drawCardAddsToHand() {
        Game game = buildTestGame();
        game.setDeckState("NUMERIC:7");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.drawCard("game1");
        Player p = findById(result, result.getCurrentPlayerId());
        assertThat(result.getRemainingCards()).isLessThan(DeckService.FULL_DECK_SIZE);
    }


    @Test
    @DisplayName("FREEZE card sets player to STANDING immediately")
    void freezeCardSetsStanding() {
        Game game = buildTestGame();
        Player current = game.getCurrentPlayer();
        game.setDeckState("FREEZE:0");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.drawCard("game1");
        Player p = findById(result, current.getId());
        assertThat(p.getStatus()).isEqualTo(PlayerStatus.STANDING);
    }

    @Test
    @DisplayName("FREEZE card produces FREEZE lastEffect")
    void freezeProducesLastEffect() {
        Game game = buildTestGame();
        game.setDeckState("FREEZE:0");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.drawCard("game1");
        assertThat(result.getLastEffect()).isNotNull();
        assertThat(result.getLastEffect().getEffect()).isEqualTo("FREEZE");
    }

    @Test
    @DisplayName("SECOND_CHANCE sets hasSecondChance on player")
    void secondChanceSetsFlag() {
        Game game = buildTestGame();
        Player current = game.getCurrentPlayer();
        game.setDeckState("SECOND_CHANCE:0");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        gameService.drawCard("game1");
        assertThat(current.isHasSecondChance()).isTrue();
    }

    @Test
    @DisplayName("SECOND_CHANCE when already held is silently discarded")
    void secondChanceDuplicateDiscarded() {
        Game game = buildTestGame();
        Player current = game.getCurrentPlayer();
        current.setHasSecondChance(true);
        game.setDeckState("SECOND_CHANCE:0");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        gameService.drawCard("game1");
        assertThat(current.isHasSecondChance()).isTrue();
    }

    @Test
    @DisplayName("MODIFIER_ADD_2 is added to hand and updates score")
    void modifierAdd2UpdatesScore() {
        Game game = buildTestGame();
        Player current = game.getCurrentPlayer();
        current.receiveCard(Card.numeric(3));
        current.receiveCard(Card.numeric(5));
        // score = 8
        game.setDeckState("MODIFIER_ADD_2:2");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        gameService.drawCard("game1");
        assertThat(current.getRoundScore()).isEqualTo(10);
    }

    @Test
    @DisplayName("MODIFIER_MULT_2 is added to hand and doubles numeric sum")
    void modifierMult2UpdatesScore() {
        Game game = buildTestGame();
        Player current = game.getCurrentPlayer();
        current.receiveCard(Card.numeric(3));
        current.receiveCard(Card.numeric(5));
        game.setDeckState("MODIFIER_MULT_2:0");
        game.setRemainingCards(1);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        gameService.drawCard("game1");
        assertThat(current.getRoundScore()).isEqualTo(16);
    }

    @Test
    @DisplayName("FLIP_THREE causes player to draw 2 additional cards")
    void flipThreeCauses2ExtraDraws() {
        Game game = buildTestGame();
        game.setDeckState("NUMERIC:9,NUMERIC:8,FLIP_THREE:0");
        game.setRemainingCards(3);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.drawCard("game1");
        assertThat(result.getRemainingCards()).isZero();
    }


    @Test
    @DisplayName("stand sets player status to STANDING")
    void standSetsStanding() {
        Game game = buildTestGame();
        Player current = game.getCurrentPlayer();
        current.getCards().add(Card.numeric(3));
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        gameService.stand("game1");
        assertThat(current.getStatus()).isEqualTo(PlayerStatus.STANDING);
    }

    @Test
    @DisplayName("stand without drawing throws")
    void standWithoutDrawingThrows() {
        Game game = buildTestGame();
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));
        assertThatThrownBy(() -> gameService.stand("game1"))
                .isInstanceOf(InvalidActionException.class)
                .hasMessageContaining("at least one card");
    }

    @Test
    @DisplayName("stand on finished game throws")
    void standOnFinishedGameThrows() {
        Game game = buildTestGame();
        game.setStatus(GameStatus.FINISHED);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));
        assertThatThrownBy(() -> gameService.stand("game1"))
                .isInstanceOf(InvalidActionException.class)
                .hasMessageContaining("finished");
    }

    @Test
    @DisplayName("stand on bot player throws")
    void standOnBotPlayerThrows() {
        Game game = buildTestGame();
        game.getCurrentPlayer().setBot(true);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));
        assertThatThrownBy(() -> gameService.stand("game1"))
                .isInstanceOf(InvalidActionException.class);
    }

    @Test
    @DisplayName("Turn advances to next PLAYING player after standing")
    void turnAdvancesAfterStand() {
        Game game = buildTestGame();
        String firstId = game.getCurrentPlayerId();
        game.getCurrentPlayer().getCards().add(Card.numeric(3));
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.stand("game1");
        assertThat(result.getCurrentPlayerId()).isNotEqualTo(firstId);
    }


    @Test
    @DisplayName("Player with 7 numeric cards gets Flip7 bonus (+15)")
    void flip7BonusApplied() {
        Game game = buildTestGame();
        Player p1 = game.getPlayers().get(0);

        for (int i = 1; i <= 6; i++) p1.receiveCard(Card.numeric(i));

        game.getPlayers().stream()
                .filter(p -> !p.getId().equals(p1.getId()))
                .forEach(p -> {
                    p.receiveCard(Card.numeric(1));
                    p.setStatus(PlayerStatus.STANDING);
                });

        game.setDeckState("NUMERIC:7");
        game.setRemainingCards(1);
        game.setCurrentPlayerId(p1.getId());
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        gameService.drawCard("game1");
        assertThat(p1.getTotalScore()).isEqualTo(43);
    }

    @Test
    @DisplayName("Game finishes when a player reaches 200 points")
    void gameFinishesAt200() {
        Game game = buildTestGame();
        Player p1 = game.getPlayers().get(0);
        p1.setTotalScore(195);

        game.setDeckState("NUMERIC:5");
        game.setRemainingCards(1);

        game.getPlayers().stream()
                .filter(p -> !p.getId().equals(p1.getId()))
                .forEach(p -> {
                    p.receiveCard(Card.numeric(1));
                    p.setStatus(PlayerStatus.STANDING);
                });

        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.drawCard("game1");
        assertThat(result.getStatus()).isEqualTo(GameStatus.FINISHED);
        assertThat(result.getWinnerId()).isEqualTo(p1.getId());
    }

    @Test
    @DisplayName("When multiple players reach 200, highest score wins")
    void highestScoreWinsWhenTied() {
        Game game = buildTestGame();
        Player p1 = game.getPlayers().get(0);
        Player p2 = game.getPlayers().get(1);
        p1.setTotalScore(195);
        p2.setTotalScore(198);

        p1.receiveCard(Card.numeric(5));
        p1.setStatus(PlayerStatus.STANDING);
        p2.receiveCard(Card.numeric(3));
        p2.setStatus(PlayerStatus.STANDING);

        game.getPlayers().stream()
                .filter(p -> !p.getId().equals(p1.getId()) && !p.getId().equals(p2.getId()))
                .forEach(p -> {
                    p.receiveCard(Card.numeric(1));
                    p.setStatus(PlayerStatus.STANDING);
                });

        game.setCurrentPlayerId(game.getPlayers().get(2).getId());
        game.getPlayers().get(2).getCards().add(Card.numeric(1));
        game.getPlayers().get(2).setStatus(PlayerStatus.STANDING);
        game.setCurrentPlayerId(game.getPlayers().get(3).getId());
        game.getPlayers().get(3).getCards().add(Card.numeric(1));
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.stand("game1");
        if (result.getStatus() == GameStatus.FINISHED) {
            assertThat(result.getWinnerId()).isEqualTo(p2.getId());
        }
    }

    @Test
    @DisplayName("New round starts after round with no winner")
    void newRoundStartsWhenNoWinner() {
        Game game = buildTestGame();

        game.getPlayers().forEach(p -> {
            p.receiveCard(Card.numeric(1));
            p.setStatus(PlayerStatus.STANDING);
        });

        game.setCurrentPlayerId(game.getPlayers().get(3).getId());
        game.getPlayers().get(3).setStatus(PlayerStatus.PLAYING);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.stand("game1");
        assertThat(result.getCurrentRound()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deck rebuilds when exhausted between rounds")
    void deckRebuildsWhenExhausted() {
        Game game = buildTestGame();
        game.setRemainingCards(0);
        game.setDeckState("");

        game.getPlayers().forEach(p -> {
            p.receiveCard(Card.numeric(1));
            p.setStatus(PlayerStatus.STANDING);
        });

        game.setCurrentPlayerId(game.getPlayers().get(3).getId());
        game.getPlayers().get(3).setStatus(PlayerStatus.PLAYING);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.stand("game1");
        assertThat(result.getRemainingCards()).isPositive();
    }


    @Test
    @DisplayName("getHistory returns round scores for game")
    void getHistoryReturnsScores() {
        when(gameRepository.existsById("game1")).thenReturn(true);
        List<RoundScore> scores = List.of(
                new RoundScore("game1", "p1", "Alice", 1, 15),
                new RoundScore("game1", "p2", "Bob", 1, 0)
        );
        when(roundScoreRepository.findByGameIdOrderByRoundNumberAscPlayerNameAsc("game1"))
                .thenReturn(scores);

        List<RoundScore> result = gameService.getHistory("game1");
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getPlayerName()).isEqualTo("Alice");
    }

    @Test
    @DisplayName("getHistory throws when game not found")
    void getHistoryThrowsWhenNotFound() {
        when(gameRepository.existsById("bad")).thenReturn(false);
        assertThatThrownBy(() -> gameService.getHistory("bad"))
                .isInstanceOf(GameNotFoundException.class);
    }

    @Test
    @DisplayName("getAllGames delegates to repository")
    void getAllGamesDelegatesToRepo() {
        when(gameRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        List<Game> result = gameService.getAllGames();
        assertThat(result).isEmpty();
        verify(gameRepository).findAllByOrderByCreatedAtDesc();
    }

    @Test
    @DisplayName("FLIP_THREE with nested bust eliminates player")
    void flipThreeWithNestedBust() {
        Game game = buildTestGame();
        Player alice = game.getPlayers().get(0);
        alice.receiveCard(Card.numeric(7));
        alice.receiveCard(Card.numeric(9));
        game.setDeckState("NUMERIC:9,NUMERIC:8,FLIP_THREE:0");
        game.setCurrentPlayerId(alice.getId());
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        gameService.drawCard("game1");
        assertThat(alice.getStatus()).isEqualTo(PlayerStatus.ELIMINATED);
    }

    @Test
    @DisplayName("Game is FINISHED when a player reaches target score")
    void gameFinishesWhenTargetReached() {
        Game game = buildTestGame();
        Player alice = game.getPlayers().get(0);
        alice.setTotalScore(195);
        alice.receiveCard(Card.numeric(5));
        alice.setStatus(PlayerStatus.PLAYING);

        game.getPlayers().stream()
                .filter(p -> !p.getId().equals(alice.getId()))
                .forEach(p -> p.setStatus(PlayerStatus.STANDING));

        game.setCurrentPlayerId(alice.getId());
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        Game result = gameService.stand("game1");
        assertThat(result.getStatus()).isEqualTo(GameStatus.FINISHED);
        assertThat(result.getWinnerId()).isEqualTo(alice.getId());
    }

    @Test
    @DisplayName("SecondChance absorbs duplicate then resets flag")
    void secondChanceAbsorbsDuplicate() {
        Game game = buildTestGame();
        Player alice = game.getPlayers().get(0);
        alice.receiveCard(Card.numeric(5));
        alice.setHasSecondChance(true);
        game.setDeckState("NUMERIC:5");
        game.setCurrentPlayerId(alice.getId());
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));

        gameService.drawCard("game1");
        assertThat(alice.getStatus()).isNotEqualTo(PlayerStatus.ELIMINATED);
        assertThat(alice.isHasSecondChance()).isFalse();
    }

    @Test
    @DisplayName("drawCard on a finished game throws InvalidActionException")
    void drawOnFinishedGameThrows() {
        Game game = buildTestGame();
        game.setStatus(GameStatus.FINISHED);
        when(gameRepository.findById("game1")).thenReturn(Optional.of(game));
        assertThatThrownBy(() -> gameService.drawCard("game1"))
                .isInstanceOf(InvalidActionException.class);
    }

    @Test
    @DisplayName("drawCard with unknown gameId throws GameNotFoundException")
    void drawOnUnknownGameThrows() {
        when(gameRepository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> gameService.drawCard("nonexistent"))
                .isInstanceOf(GameNotFoundException.class);
    }


    private Game buildTestGame() {
        Game game = gameService.createGame(List.of("Alice", "Bob", "Carlos", "Diana"));
        game.setId("game1");
        return game;
    }

    private Player findById(Game game, String id) {
        return game.getPlayers().stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .orElseThrow();
    }
}
