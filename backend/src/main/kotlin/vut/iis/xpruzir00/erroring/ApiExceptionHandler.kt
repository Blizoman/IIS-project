package vut.iis.xpruzir00.erroring

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

class NotFoundException : RuntimeException()

class BadRequestException(
	message: String,
) : RuntimeException(message)

@RestControllerAdvice
class ApiExceptionHandler {
	@ExceptionHandler(NotFoundException::class)
	fun handleNotFound(): ResponseEntity<Unit> = ResponseEntity.notFound().build()

	@ExceptionHandler(BadRequestException::class)
	fun handleBadRequest(ex: BadRequestException): ResponseEntity<List<String>> =
		ResponseEntity.status(HttpStatus.BAD_REQUEST).body(listOf(ex.message ?: "invalid"))

	@ExceptionHandler(MethodArgumentNotValidException::class)
	fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<List<String>> =
		ResponseEntity
			.status(HttpStatus.BAD_REQUEST)
			.body(ex.bindingResult.fieldErrors.map { "${it.field}: ${it.defaultMessage}" })
}
