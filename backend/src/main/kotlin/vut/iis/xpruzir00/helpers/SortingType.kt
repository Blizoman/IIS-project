package vut.iis.xpruzir00.helpers

import java.time.LocalDateTime

enum class SortingType {
	NONE,
	ASC,
	DESC,
}

/** Orders by `date` in `sortDate` direction, then by `name` in `sortName` direction, then by `fallback` */
fun <T> sortingOrder(
	sortDate: SortingType,
	date: (T) -> LocalDateTime?,
	sortName: SortingType,
	name: (T) -> String,
	fallback: Comparator<in T>,
): Comparator<T> = compareBy(sortDate.comparator(), date)
	.thenBy(sortName.comparator()) { name(it).normalizedForSearch() }
	.then(fallback)

/** Comparator in this direction with nulls last, [SortingType.NONE] keeps everything equal */
private fun <R : Comparable<R>> SortingType.comparator(): Comparator<R?> = when (this) {
	SortingType.NONE -> Comparator { _, _ -> 0 }
	SortingType.ASC -> nullsLast(naturalOrder())
	SortingType.DESC -> nullsLast(reverseOrder())
}
