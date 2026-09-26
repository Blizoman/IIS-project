package vut.iis.xpruzir00.helpers

import java.text.Normalizer

/** Find diacritic marks */
private val DIACRITICS_REGEX = "\\p{M}".toRegex()

fun String.normalizedForSearch(): String =
	Normalizer.normalize(this, Normalizer.Form.NFD).replace(DIACRITICS_REGEX, "").lowercase()
