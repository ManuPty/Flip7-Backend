package com.flip7.service;

import com.flip7.model.Card;
import com.flip7.model.CardType;
import com.flip7.model.Player;
import com.flip7.model.PlayerStatus;
import org.springframework.stereotype.Component;


@Component
public class BotStrategy {


    private static final int TOTAL_NUMERIC_CARDS = 79;

    private static final int MAX_NUMERIC_VALUE = 12;


    private static final double BUST_PROB_THRESHOLD = 0.40;

    private static final int MIN_NUMERIC_BEFORE_STAND = 2;


    private static final int MIN_SCORE_TO_STAND = 10;


    public boolean shouldDraw(Player bot) {
        if (bot.getStatus() != PlayerStatus.PLAYING) return false;

        long numericCount = bot.getCards().stream()
                .filter(Card::isNumeric)
                .count();

        if (numericCount < MIN_NUMERIC_BEFORE_STAND) return true;

        if (numericCount >= 5) return true;

        if (bot.getRoundScore() < MIN_SCORE_TO_STAND) return true;

        double bustProbability = computeBustProbability(bot);
        return bustProbability < BUST_PROB_THRESHOLD;
    }


    double computeBustProbability(Player bot) {
        java.util.Set<Integer> heldValues = new java.util.HashSet<>();
        for (Card c : bot.getCards()) {
            if (c.isNumeric()) heldValues.add(c.getValue());
        }

        if (heldValues.isEmpty()) return 0.0;

        int dangerousCards = 0;
        for (int v = 0; v <= MAX_NUMERIC_VALUE; v++) {
            if (heldValues.contains(v)) {
                int cardCount = (v == 0) ? 1 : v;
                dangerousCards += cardCount;
            }
        }

        return (double) dangerousCards / TOTAL_NUMERIC_CARDS;
    }
}