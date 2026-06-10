package com.flip7.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Card {

    @Column(name = "card_value")
    private int value;

    @Enumerated(EnumType.STRING)
    private CardType type;

    public static Card numeric(int value) {
        return new Card(value, CardType.NUMERIC);
    }

    public static Card of(CardType type) {
        return new Card(0, type);
    }

    public boolean isNumeric() {
        return type == CardType.NUMERIC;
    }

    public boolean isModifier() {
        return type == CardType.MODIFIER_ADD_2
                || type == CardType.MODIFIER_ADD_4
                || type == CardType.MODIFIER_MULT_2;
    }

    public boolean isSpecialImmediate() {
        return type == CardType.FREEZE
                || type == CardType.FLIP_THREE
                || type == CardType.SECOND_CHANCE;
    }
}   