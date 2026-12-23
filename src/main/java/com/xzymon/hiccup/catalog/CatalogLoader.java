package com.xzymon.hiccup.catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.xzymon.hiccup.catalog.domain.Kana;
import com.xzymon.hiccup.catalog.domain.KanaSimilarity;
import com.xzymon.hiccup.catalog.domain.Topic;
import com.xzymon.hiccup.catalog.domain.Word;
import com.xzymon.hiccup.catalog.domain.WordKana;
import com.xzymon.hiccup.catalog.domain.WordTranslation;
import com.xzymon.hiccup.catalog.repository.KanaRepository;
import com.xzymon.hiccup.catalog.repository.KanaSimilarityRepository;
import com.xzymon.hiccup.catalog.repository.TopicRepository;
import com.xzymon.hiccup.catalog.repository.WordKanaRepository;
import com.xzymon.hiccup.catalog.repository.WordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Wczytuje cały słownik do pamięci. Zmienia się tylko przez migracje, więc cache żyje do restartu. */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CatalogLoader {

	private static final String LANG = "pl";

	private final KanaRepository kanaRepository;
	private final KanaSimilarityRepository similarityRepository;
	private final WordRepository wordRepository;
	private final WordKanaRepository wordKanaRepository;
	private final TopicRepository topicRepository;

	/** Wszystkie znaki w kolejności nauki. */
	@Cacheable("kana")
	public List<KanaItem> kana() {
		return kanaRepository.findAll().stream()
				.sorted(Comparator.comparingInt(Kana::getSortOrder).thenComparing(Kana::getId))
				.map(k -> new KanaItem(k.getId(), k.getScript(), k.getGlyph(), k.getRomaji(), k.getRomajiKunrei(),
						k.getCategory(), k.getGojuonRow(), k.getGojuonCol(), k.getSortOrder()))
				.toList();
	}

	/** Podobne znaki w obie strony; para o dwóch rodzajach podobieństwa ma większą z wag. */
	@Cacheable("similarities")
	public Map<Integer, List<SimilarKana>> similarities() {
		Map<Integer, Map<Integer, Integer>> weights = new HashMap<>();
		for (KanaSimilarity s : similarityRepository.findAll()) {
			weights.computeIfAbsent(s.getKanaAId(), _ -> new HashMap<>())
					.merge(s.getKanaBId(), s.getWeight(), Math::max);
			weights.computeIfAbsent(s.getKanaBId(), _ -> new HashMap<>())
					.merge(s.getKanaAId(), s.getWeight(), Math::max);
		}
		Map<Integer, List<SimilarKana>> result = new HashMap<>();
		weights.forEach((id, others) -> {
			List<SimilarKana> similar = new ArrayList<>();
			others.forEach((other, weight) -> similar.add(new SimilarKana(other, weight)));
			result.put(id, List.copyOf(similar));
		});
		return Map.copyOf(result);
	}

	/** Wszystkie słowa od najłatwiejszych. */
	@Cacheable("words")
	public List<WordItem> words() {
		Map<Integer, Set<Integer>> kanaByWord = wordKanaRepository.findAll().stream()
				.collect(Collectors.groupingBy(WordKana::getWordId,
						Collectors.mapping(WordKana::getKanaId, Collectors.toUnmodifiableSet())));
		return wordRepository.findAll().stream()
				.sorted(Comparator.comparingInt(Word::getDifficulty).thenComparing(Word::getId))
				.map(w -> new WordItem(w.getId(), w.getKana(), w.getRomaji(), w.getRomajiKunrei(),
						w.getTranslations().stream().filter(t -> t.getLang().equals(LANG))
								.map(WordTranslation::getText).toList(),
						w.getTopics().stream().map(Topic::getId).toList(),
						w.getDifficulty(), w.getNotes(), kanaByWord.getOrDefault(w.getId(), Set.of())))
				.toList();
	}

	@Cacheable("topics")
	public List<TopicItem> topics() {
		return topicRepository.findAll().stream()
				.map(t -> new TopicItem(t.getId(), t.getName()))
				.sorted(Comparator.comparingInt(TopicItem::id))
				.toList();
	}

}
