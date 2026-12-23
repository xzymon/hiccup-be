package com.xzymon.hiccup.catalog;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.xzymon.hiccup.catalog.domain.Script;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Dane słownikowe (tylko odczyt, z pamięci podręcznej). */
@Service
@RequiredArgsConstructor
public class CatalogService {

	private final CatalogLoader loader;

	public List<KanaItem> kana() {
		return loader.kana();
	}

	public List<KanaItem> kana(Script script) {
		return loader.kana().stream().filter(k -> k.script() == script).toList();
	}

	public Map<Integer, KanaItem> kanaById() {
		return loader.kana().stream().collect(Collectors.toMap(KanaItem::id, Function.identity()));
	}

	public List<WordItem> words() {
		return loader.words();
	}

	/** Słowa z podanego tematu ({@code null} = wszystkie). */
	public List<WordItem> words(Integer topicId) {
		return loader.words().stream().filter(w -> topicId == null || w.topicIds().contains(topicId)).toList();
	}

	public Map<Integer, WordItem> wordsById() {
		return loader.words().stream().collect(Collectors.toMap(WordItem::id, Function.identity()));
	}

	public List<TopicItem> topics() {
		return loader.topics();
	}

	public List<SimilarKana> similarTo(int kanaId) {
		return loader.similarities().getOrDefault(kanaId, List.of());
	}

}
