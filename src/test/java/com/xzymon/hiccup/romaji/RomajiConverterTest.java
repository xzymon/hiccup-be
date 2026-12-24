package com.xzymon.hiccup.romaji;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RomajiConverterTest {

	@ParameterizedTest
	@CsvSource(quoteCharacter = '"', textBlock = """
			ねこ,       neko,       neko
			ちかてつ,   chikatetsu, tikatetu
			しゃしん,   shashin,    syasin
			じゃま,     jama,       zyama
			ふじ,       fuji,       huzi
			つづく,     tsuzuku,    tuzuku
			おとうさん, otousan,    otousan
			おかあさん, okaasan,    okaasan
			くうき,     kuuki,      kuuki
			きって,     kitte,      kitte
			ざっし,     zasshi,     zassi
			まっちゃ,   matcha,     mattya
			きんえん,   kin'en,     kin'en
			ほんや,     hon'ya,     hon'ya
			こんにゃく, konnyaku,   konnyaku
			こんな,     konna,      konna
			これ は ほん です, kore wa hon desu, kore wa hon desu
			すし を たべます,  sushi o tabemasu, susi o tabemasu
			うち へ いきます,  uchi e ikimasu,   uti e ikimasu
			はな,       hana,       hana
			""")
	void convertsAccordingToProjectRules(String kana, String hepburn, String kunrei) {
		assertThat(RomajiConverter.toHepburn(kana)).isEqualTo(hepburn);
		assertThat(RomajiConverter.toKunrei(kana)).isEqualTo(kunrei);
	}

	@Test
	void splitsYoonAsOneElement() {
		assertThat(RomajiConverter.split("きゃっかん")).containsExactly("きゃ", "っ", "か", "ん");
	}

	@ParameterizedTest
	@ValueSource(strings = { "ネコ", "猫", "あっ", "っあ", "かっっか", "ゃ" })
	void rejectsUnsupportedSpelling(String kana) {
		assertThatIllegalArgumentException().isThrownBy(() -> RomajiConverter.toHepburn(kana));
	}

}
