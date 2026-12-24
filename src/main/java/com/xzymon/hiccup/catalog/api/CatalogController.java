package com.xzymon.hiccup.catalog.api;

import java.util.List;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.domain.Script;
import com.xzymon.hiccup.generated.api.CatalogApi;
import com.xzymon.hiccup.generated.model.CharacterDto;
import com.xzymon.hiccup.generated.model.KanaCategoryDto;
import com.xzymon.hiccup.generated.model.KanaDto;
import com.xzymon.hiccup.generated.model.ScriptDto;
import com.xzymon.hiccup.generated.model.SeriesDto;
import com.xzymon.hiccup.generated.model.TopicDto;
import com.xzymon.hiccup.generated.model.WordDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class CatalogController implements CatalogApi {

	private final CatalogService catalog;

	@Override
	public ResponseEntity<List<KanaDto>> listKana(ScriptDto script, List<KanaCategoryDto> category) {
		return ResponseEntity.ok(catalog.kana(Script.valueOf(script.name())).stream()
				.map(CatalogMapper::toDto)
				.filter(k -> category == null || category.isEmpty() || category.contains(k.getCategory()))
				.toList());
	}

	@Override
	public ResponseEntity<List<WordDto>> listWords(Integer topicId, Integer containsKanaId) {
		return ResponseEntity.ok(catalog.words(topicId).stream()
				.filter(w -> containsKanaId == null || w.kanaIds().contains(containsKanaId))
				.map(CatalogMapper::toDto)
				.toList());
	}

	@Override
	public ResponseEntity<List<TopicDto>> listTopics() {
		return ResponseEntity.ok(catalog.topics().stream()
				.map(t -> new TopicDto().id(t.id()).name(t.name()).wordCount(catalog.words(t.id()).size()))
				.toList());
	}

	@Override
	public ResponseEntity<List<SeriesDto>> listSeries() {
		return ResponseEntity.ok(catalog.series().stream()
				.map(s -> new SeriesDto().id(s.id()).name(s.name())
						.characterCount(catalog.characters(s.id()).size()))
				.toList());
	}

	@Override
	public ResponseEntity<List<CharacterDto>> listCharacters(Integer seriesId) {
		return ResponseEntity.ok(catalog.characters(seriesId).stream().map(CatalogMapper::toDto).toList());
	}

}
