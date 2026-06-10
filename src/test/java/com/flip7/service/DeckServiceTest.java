package com.flip7.service;

import com.flip7.model.Card;
import com.flip7.model.CardType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.*;

@DisplayName("DeckService Unit Tests")
class DeckServiceTest {

    private DeckService deckService;

    @BeforeEach
    void setUp() {
        deckService = new DeckService();
    }


    @Test
    @DisplayName("Full deck has exactly 92 cards")
    void fullDeckHasCorrectSize() {
        List<Card> deck = deckService.buildDeckCards();
        assertThat(deck).hasSize(DeckService.FULL_DECK_SIZE);
    }

    @Test
    @DisplayName("Numeric subset has exactly 79 cards")
    void numericSubsetSize() {
        List<Card> deck = deckService.buildDeckCards();
        long numeric = deck.stream().filter(c -> c.getType() == CardType.NUMERIC).count();
        assertThat(numeric).isEqualTo(DeckService.NUMERIC_DECK_SIZE);
    }

    @Test
    @DisplayName("Card 0 appears exactly once")
    void zeroAppearsOnce() {
        List<Card> deck = deckService.buildDeckCards();
        long count = deck.stream()
                .filter(c -> c.getType() == CardType.NUMERIC && c.getValue() == 0)
                .count();
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Card N appears exactly N times for N=1..12")
    void cardNAppearsNTimes() {
        List<Card> deck = deckService.buildDeckCards();
        Map<Integer, Long> freq = deck.stream()
                .filter(c -> c.getType() == CardType.NUMERIC)
                .collect(Collectors.groupingBy(Card::getValue, Collectors.counting()));

        for (int n = 1; n <= DeckService.MAX_NUMERIC_VALUE; n++) {
            int finalN = n;
            assertThat(freq.get(n))
                    .as("Card %d should appear %d times", finalN, finalN)
                    .isEqualTo((long) n);
        }
    }

    @Test
    @DisplayName("Deck has exactly 3 FREEZE cards")
    void deckHasThreeFreeze() {
        long count = deckService.buildDeckCards().stream()
                .filter(c -> c.getType() == CardType.FREEZE).count();
        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Deck has exactly 2 FLIP_THREE cards")
    void deckHasTwoFlipThree() {
        long count = deckService.buildDeckCards().stream()
                .filter(c -> c.getType() == CardType.FLIP_THREE).count();
        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("Deck has exactly 2 SECOND_CHANCE cards")
    void deckHasTwoSecondChance() {
        long count = deckService.buildDeckCards().stream()
                .filter(c -> c.getType() == CardType.SECOND_CHANCE).count();
        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("Deck has exactly 3 MODIFIER_ADD_2 cards")
    void deckHasThreeAdd2() {
        long count = deckService.buildDeckCards().stream()
                .filter(c -> c.getType() == CardType.MODIFIER_ADD_2).count();
        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Deck has exactly 2 MODIFIER_ADD_4 cards")
    void deckHasTwoAdd4() {
        long count = deckService.buildDeckCards().stream()
                .filter(c -> c.getType() == CardType.MODIFIER_ADD_4).count();
        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("Deck has exactly 2 MODIFIER_MULT_2 cards")
    void deckHasTwoMult2() {
        long count = deckService.buildDeckCards().stream()
                .filter(c -> c.getType() == CardType.MODIFIER_MULT_2).count();
        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("MODIFIER_ADD_2 cards have value 2")
    void add2CardsHaveValue2() {
        deckService.buildDeckCards().stream()
                .filter(c -> c.getType() == CardType.MODIFIER_ADD_2)
                .forEach(c -> assertThat(c.getValue()).isEqualTo(2));
    }

    @Test
    @DisplayName("MODIFIER_ADD_4 cards have value 4")
    void add4CardsHaveValue4() {
        deckService.buildDeckCards().stream()
                .filter(c -> c.getType() == CardType.MODIFIER_ADD_4)
                .forEach(c -> assertThat(c.getValue()).isEqualTo(4));
    }


    @Test
    @DisplayName("Shuffled deck serializes to correct size")
    void shuffledDeckCorrectSize() {
        String serialized = deckService.buildShuffledDeck();
        assertThat(deckService.remainingCards(serialized)).isEqualTo(DeckService.FULL_DECK_SIZE);
    }


    @Test
    @DisplayName("Drawing a card reduces deck size by 1")
    void drawReducesDeckSize() {
        String deck = deckService.buildShuffledDeck();
        int before = deckService.remainingCards(deck);
        DeckService.DrawResult result = deckService.drawCard(deck);
        assertThat(result.remainingCards()).isEqualTo(before - 1);
    }

    @Test
    @DisplayName("Drawing from empty deck rebuilds and returns a card")
    void drawFromEmptyRebuilds() {
        DeckService.DrawResult result = deckService.drawCard("");
        assertThat(result.card()).isNotNull();
        assertThat(result.remainingCards()).isEqualTo(DeckService.FULL_DECK_SIZE - 1);
    }

    @Test
    @DisplayName("Can draw all 92 cards from a fresh deck")
    void canDrawAllCards() {
        String deck = deckService.buildShuffledDeck();
        for (int i = 0; i < DeckService.FULL_DECK_SIZE; i++) {
            DeckService.DrawResult result = deckService.drawCard(deck);
            deck = result.newDeckState();
        }
        assertThat(deckService.remainingCards(deck)).isZero();
    }


    @Test
    @DisplayName("Serialization round-trip preserves all cards")
    void serializationRoundTrip() {
        List<Card> original = deckService.buildDeckCards();
        String serialized = deckService.serializeDeck(original);
        List<Card> restored = deckService.deserializeDeck(serialized);

        assertThat(restored).hasSize(original.size());
        for (int i = 0; i < original.size(); i++) {
            assertThat(restored.get(i).getType()).isEqualTo(original.get(i).getType());
            assertThat(restored.get(i).getValue()).isEqualTo(original.get(i).getValue());
        }
    }

    @Test
    @DisplayName("remainingCards returns 0 for null and blank")
    void remainingCardsOnEmpty() {
        assertThat(deckService.remainingCards("")).isZero();
        assertThat(deckService.remainingCards(null)).isZero();
    }

    @Test
    @DisplayName("remainingCards returns 1 for single card")
    void remainingCardsSingleCard() {
        assertThat(deckService.remainingCards("NUMERIC:5")).isEqualTo(1);
    }

    @Test
    @DisplayName("Empty deck serializes to empty string")
    void emptyDeckSerializesToEmpty() {
        assertThat(deckService.serializeDeck(List.of())).isEmpty();
    }

    @Test
    @DisplayName("Deserialize empty string returns empty list")
    void deserializeEmptyString() {
        assertThat(deckService.deserializeDeck("")).isEmpty();
        assertThat(deckService.deserializeDeck(null)).isEmpty();
    }
}
