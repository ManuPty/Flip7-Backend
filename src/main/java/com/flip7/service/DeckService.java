package com.flip7.service;

import com.flip7.model.Card;
import com.flip7.model.CardType;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


@Service
public class DeckService {

    public static final int MAX_NUMERIC_VALUE = 12;
    public static final int NUMERIC_DECK_SIZE = 79; // 1 + sum(1..12)
    public static final int FULL_DECK_SIZE = 93;


    public String buildShuffledDeck() {
        List<Card> deck = buildDeckCards();
        Collections.shuffle(deck);
        return serializeDeck(deck);
    }

    public DrawResult drawCard(String deckState) {
        List<Card> deck = deserializeDeck(deckState);
        if (deck.isEmpty()) {
            deck = buildDeckCards();
            Collections.shuffle(deck);
        }
        Card drawn = deck.removeLast();
        return new DrawResult(drawn, serializeDeck(deck), deck.size());
    }

    public int remainingCards(String deckState) {
        if (deckState == null || deckState.isBlank()) return 0;
        return (int) deckState.chars().filter(c -> c == ',').count() + 1;
    }


    List<Card> buildDeckCards() {
        List<Card> deck = new ArrayList<>();

        for (int n = 0; n <= MAX_NUMERIC_VALUE; n++) {
            int count = (n == 0) ? 1 : n;
            for (int i = 0; i < count; i++) {
                deck.add(Card.numeric(n));
            }
        }

        for (int i = 0; i < 3; i++) deck.add(Card.of(CardType.FREEZE));
        for (int i = 0; i < 2; i++) deck.add(Card.of(CardType.FLIP_THREE));
        for (int i = 0; i < 2; i++) deck.add(Card.of(CardType.SECOND_CHANCE));

        // Modifier cards (value is the amount they add/multiply)
        for (int i = 0; i < 3; i++) deck.add(new Card(2, CardType.MODIFIER_ADD_2));
        for (int i = 0; i < 2; i++) deck.add(new Card(4, CardType.MODIFIER_ADD_4));
        for (int i = 0; i < 2; i++) deck.add(new Card(0, CardType.MODIFIER_MULT_2));

        return deck;
    }


    String serializeDeck(List<Card> deck) {
        if (deck.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < deck.size(); i++) {
            if (i > 0) sb.append(',');
            Card c = deck.get(i);
            sb.append(c.getType().name()).append(':').append(c.getValue());
        }
        return sb.toString();
    }

    List<Card> deserializeDeck(String deckState) {
        if (deckState == null || deckState.isBlank()) return new ArrayList<>();
        String[] parts = deckState.split(",");
        List<Card> deck = new ArrayList<>(parts.length);
        for (String part : parts) {
            String[] kv = part.trim().split(":");
            CardType type = CardType.valueOf(kv[0]);
            int value = Integer.parseInt(kv[1]);
            deck.add(new Card(value, type));
        }
        return deck;
    }


    public record DrawResult(Card card, String newDeckState, int remainingCards) {}
}
