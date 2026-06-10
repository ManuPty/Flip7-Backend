package com.flip7.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Player Unit Tests")
class PlayerTest {

    private Player player;

    @BeforeEach
    void setUp() {
        player = new Player();
        player.setStatus(PlayerStatus.PLAYING);
    }

    @Test
    @DisplayName("New player has zero scores and empty hand")
    void newPlayerInitialState() {
        assertThat(player.getTotalScore()).isZero();
        assertThat(player.getRoundScore()).isZero();
        assertThat(player.getCards()).isEmpty();
        assertThat(player.isHasSecondChance()).isFalse();
        assertThat(player.isBot()).isFalse();
    }

    @Test
    @DisplayName("receiveCard adds numeric card and updates round score")
    void receiveNumericCardUpdatesScore() {
        player.receiveCard(Card.numeric(5));
        player.receiveCard(Card.numeric(3));
        assertThat(player.getCards()).hasSize(2);
        assertThat(player.getRoundScore()).isEqualTo(8);
    }

    @Test
    @DisplayName("receiveCard with MODIFIER_ADD_2 adds to score")
    void receiveModifierAdd2() {
        player.receiveCard(Card.numeric(3));
        player.receiveCard(Card.numeric(5));
        player.receiveCard(new Card(2, CardType.MODIFIER_ADD_2));
        assertThat(player.getRoundScore()).isEqualTo(10);
    }

    @Test
    @DisplayName("receiveCard with MODIFIER_ADD_4 adds 4 to score")
    void receiveModifierAdd4() {
        player.receiveCard(Card.numeric(3));
        player.receiveCard(Card.numeric(5));
        player.receiveCard(new Card(4, CardType.MODIFIER_ADD_4));
        assertThat(player.getRoundScore()).isEqualTo(12);
    }

    @Test
    @DisplayName("receiveCard with MODIFIER_MULT_2 multiplies score by 2")
    void receiveModifierMult2() {
        player.receiveCard(Card.numeric(3));
        player.receiveCard(Card.numeric(5));
        player.receiveCard(new Card(0, CardType.MODIFIER_MULT_2));
        assertThat(player.getRoundScore()).isEqualTo(16);
    }

    @Test
    @DisplayName("Score formula: MULT_2 applies first, then ADD")
    void scoreFormulaMulThenAdd() {
        player.receiveCard(Card.numeric(3));
        player.receiveCard(Card.numeric(5));
        player.receiveCard(new Card(0, CardType.MODIFIER_MULT_2));
        player.receiveCard(new Card(2, CardType.MODIFIER_ADD_2));
        assertThat(player.getRoundScore()).isEqualTo(18);
    }

    @Test
    @DisplayName("Two MODIFIER_MULT_2 cards multiply by 4")
    void twoMult2CardsMultiplyBy4() {
        player.receiveCard(Card.numeric(3));
        player.receiveCard(Card.numeric(5));
        player.receiveCard(new Card(0, CardType.MODIFIER_MULT_2));
        player.receiveCard(new Card(0, CardType.MODIFIER_MULT_2));
        assertThat(player.getRoundScore()).isEqualTo(32);
    }

    @Test
    @DisplayName("hasCard returns true when numeric card is in hand")
    void hasCardDetectsDuplicate() {
        player.receiveCard(Card.numeric(7));
        assertThat(player.hasCard(7)).isTrue();
    }

    @Test
    @DisplayName("hasCard returns false when numeric card is absent")
    void hasCardReturnsFalseWhenAbsent() {
        player.receiveCard(Card.numeric(3));
        assertThat(player.hasCard(5)).isFalse();
    }

    @Test
    @DisplayName("numericCardCount counts only numeric cards")
    void numericCardCountIgnoresModifiers() {
        player.receiveCard(Card.numeric(3));
        player.receiveCard(Card.numeric(5));
        player.receiveCard(new Card(2, CardType.MODIFIER_ADD_2));
        assertThat(player.numericCardCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("eliminate clears cards, roundScore and sets ELIMINATED")
    void eliminateClearsHand() {
        player.receiveCard(Card.numeric(4));
        player.receiveCard(Card.numeric(6));
        player.eliminate();
        assertThat(player.getCards()).isEmpty();
        assertThat(player.getRoundScore()).isZero();
        assertThat(player.getStatus()).isEqualTo(PlayerStatus.ELIMINATED);
    }

    @Test
    @DisplayName("resetForNewRound clears hand, score, secondChance but keeps totalScore")
    void resetForNewRound() {
        player.receiveCard(Card.numeric(5));
        player.setTotalScore(50);
        player.setStatus(PlayerStatus.STANDING);
        player.setHasSecondChance(true);

        player.resetForNewRound();

        assertThat(player.getCards()).isEmpty();
        assertThat(player.getRoundScore()).isZero();
        assertThat(player.getStatus()).isEqualTo(PlayerStatus.PLAYING);
        assertThat(player.getTotalScore()).isEqualTo(50);
        assertThat(player.isHasSecondChance()).isFalse();
    }

    @Test
    @DisplayName("Card of value 0 contributes 0 to round score")
    void zeroCardContributesZero() {
        player.receiveCard(Card.numeric(0));
        assertThat(player.getRoundScore()).isZero();
    }
}
