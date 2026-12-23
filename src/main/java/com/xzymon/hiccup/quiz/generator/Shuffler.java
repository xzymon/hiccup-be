package com.xzymon.hiccup.quiz.generator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Shuffler {

	private final RandomGenerator random;

	public <T> List<T> shuffled(Collection<T> items) {
		List<T> copy = new ArrayList<>(items);
		Collections.shuffle(copy, random);
		return copy;
	}

}
