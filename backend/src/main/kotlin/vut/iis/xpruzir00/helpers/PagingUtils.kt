package vut.iis.xpruzir00.helpers

import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable

fun <T : Any> List<T>.toPage(pageable: Pageable): Page<T> {
	val start = pageable.offset.coerceAtMost(size.toLong()).toInt()
	val end = (start + pageable.pageSize).coerceAtMost(size)
	
	return PageImpl(subList(start, end), pageable, size.toLong())
}
