package com.xzymon.hiccup.quiz.generator;

import java.util.Map;
import java.util.Set;

/**
 * Historia użytkownika potrzebna przy doborze błędnych opcji.
 *
 * @param practisedKanaIds znaki, które już się pojawiły
 * @param confusions       id znaku → (id znaku wybranego przez pomyłkę → ile razy)
 */
public record DistractorContext(Set<Integer> practisedKanaIds, Map<Integer, Map<Integer, Integer>> confusions) {
}
