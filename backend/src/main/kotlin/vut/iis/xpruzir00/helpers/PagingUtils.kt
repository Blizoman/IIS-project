package vut.iis.xpruzir00.helpers

import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

/** Response with `id`, `state` and `startDate` that `toPage` can sort */
interface Schedulable {
	val id: UUID
	val state: EventState
	val startDate: LocalDateTime?
}

private val stateOrder = listOf(EventState.ONGOING, EventState.NOT_STARTED, EventState.FINISHED)
private val startDateAsc = nullsLast<LocalDateTime>(naturalOrder())
private val startDateDesc = nullsLast<LocalDateTime>(reverseOrder())

/** Orders by state, `startDate` and `id` */
val schedulableOrder = Comparator<Schedulable> { a, b ->
	val byState = stateOrder.indexOf(a.state).compareTo(stateOrder.indexOf(b.state))
	if (byState != 0) return@Comparator byState
	
	val dateOrder =
		if (a.state == EventState.FINISHED) startDateDesc
		else startDateAsc
	
	val byDate = dateOrder.compare(a.startDate, b.startDate)
	if (byDate != 0) byDate
	else a.id.compareTo(b.id)
}

/** Sorts by state, `startDate` and `id`, then returns page `pageable` of it */
fun <T : Schedulable> List<T>.toPage(pageable: Pageable): Page<T> =
	toPage(schedulableOrder, pageable)

/** Sorts by `order`, then returns page `pageable` of it */
fun <T : Any> List<T>.toPage(
	order: Comparator<in T>,
	pageable: Pageable,
): Page<T> {
	val sorted = this.sortedWith(order)
	val start = pageable.offset.coerceAtMost(sorted.size.toLong()).toInt()
	val end = (start + pageable.pageSize).coerceAtMost(sorted.size)
	
	return PageImpl(sorted.subList(start, end), pageable, sorted.size.toLong())
}
