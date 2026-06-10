package com.flip7.service;

import com.flip7.model.Card;
import com.flip7.model.CardType;
import com.flip7.model.Player;
import com.flip7.model.PlayerStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("BotStrategy Unit Tests")
class BotStrategyTest {

    private BotStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new BotStrategy();
    }

    private Player playingPlayer() {
        Player p = new Player();
        p.setStatus(PlayerStatus.PLAYING);
        return p;
    }


    @Test
    @DisplayName("Bot with 0 cards always draws (must get at least 1)")
    void noCardsAlwaysDraw() {
        assertThat(strategy.shouldDraw(playingPlayer())).isTrue();
    }

    @Test
    @DisplayName("Bot with 1 numeric card draws (minimum before standing)")
    void oneCardDraws() {
        Player p = playingPlayer();
        p.receiveCard(Card.numeric(1));
        assertThat(strategy.shouldDraw(p)).isTrue();
    }

    @Test
    @DisplayName("Bot with low bust probability draws")
    void lowBustProbabilityDraws() {
        Player p = playingPlayer();
        p.receiveCard(Card.numeric(1));
        p.receiveCard(Card.numeric(2));
        p.receiveCard(Card.numeric(3));
        assertThat(strategy.shouldDraw(p)).isTrue();
    }

    @Test
    @DisplayName("Bot stands when bust probability is at or above threshold")
    void highBustProbabilityStands() {
        Player p = playingPlayer();
        p.receiveCard(Card.numeric(10));
        p.receiveCard(Card.numeric(11));
        p.receiveCard(Card.numeric(12));
        assertThat(strategy.shouldDraw(p)).isFalse();
    }

    @Test
    @DisplayName("Bot with 6 numeric cards always draws (chasing Flip7)")
    void sixNumericCardsAlwaysDraws() {
        Player p = playingPlayer();
        for (int i = 7; i <= 12; i++) p.receiveCard(Card.numeric(i));
        assertThat(strategy.shouldDraw(p)).isTrue();
    }

    @Test
    @DisplayName("Non-PLAYING bot returns false")
    void eliminatedBotDoesNotDraw() {
        Player p = playingPlayer();
        p.setStatus(PlayerStatus.ELIMINATED);
        assertThat(strategy.shouldDraw(p)).isFalse();
    }

    @Test
    @DisplayName("STANDING bot returns false")
    void standingBotDoesNotDraw() {
        Player p = playingPlayer();
        p.setStatus(PlayerStatus.STANDING);
        assertThat(strategy.shouldDraw(p)).isFalse();
    }


    @Test
    @DisplayName("Bust probability is 0 when no cards held")
    void bustProbabilityZeroWithNoCards() {
        Player p = playingPlayer();
        assertThat(strategy.computeBustProbability(p)).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Bust probability correct for value 0 (appears once)")
    void bustProbabilityForZero() {
        Player p = playingPlayer();
        p.receiveCard(Card.numeric(0));
        double expected = 1.0 / 79.0;
        assertThat(strategy.computeBustProbability(p)).isCloseTo(expected, within(0.001));
    }

    @Test
    @DisplayName("Bust probability correct for value 5")
    void bustProbabilityForFive() {
        Player p = playingPlayer();
        p.receiveCard(Card.numeric(5));
        double expected = 5.0 / 79.0;
        assertThat(strategy.computeBustProbability(p)).isCloseTo(expected, within(0.001));
    }

    @Test
    @DisplayName("Bust probability accumulates across multiple held values")
    void bustProbabilityMultipleValues() {
        Player p = playingPlayer();
        p.receiveCard(Card.numeric(3));
        p.receiveCard(Card.numeric(4));
        double expected = 7.0 / 79.0;
        assertThat(strategy.computeBustProbability(p)).isCloseTo(expected, within(0.001));
    }

    @Test
    @DisplayName("Modifiers do not contribute to bust probability")
    void modifiersIgnoredInBustProbability() {
        Player p = playingPlayer();
        p.receiveCard(Card.numeric(3));
        p.receiveCard(new Card(2, CardType.MODIFIER_ADD_2));
        double expected = 3.0 / 79.0;
        assertThat(strategy.computeBustProbability(p)).isCloseTo(expected, within(0.001));
    }
}
