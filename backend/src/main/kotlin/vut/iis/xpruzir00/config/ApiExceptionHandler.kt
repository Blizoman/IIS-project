package vut.iis.xpruzir00.config

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

class NotFoundException : RuntimeException()

@RestControllerAdvice
class ApiExceptionHandler {
	@ExceptionHandler(NotFoundException::class)
	fun handleNotFound(): ResponseEntity<Unit> = ResponseEntity.notFound().build()
}
