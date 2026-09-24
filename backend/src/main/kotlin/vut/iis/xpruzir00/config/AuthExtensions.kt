package vut.iis.xpruzir00.config

import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.security.crypto.password.PasswordEncoder

fun Authentication.isAdmin(): Boolean = authorities.any { it.authority == "ROLE_ADMIN" }

fun Authentication.requiresAdmin() {
	if (!this.isAdmin()) throw AccessDeniedException("Requires ADMIN role")
}

fun PasswordEncoder.getHashFrom(password: String): String = encode(password)!!

//TODO: reuse in other responses?
fun <T : Any> NotFoundRE() = ResponseEntity.notFound().build<T>()

//TODO: same with Success?
