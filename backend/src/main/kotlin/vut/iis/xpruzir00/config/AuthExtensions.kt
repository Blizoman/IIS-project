package vut.iis.xpruzir00.config

import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.Optional

fun Authentication.isAdmin(): Boolean = authorities.any { it.authority == "ROLE_ADMIN" }

fun Authentication.requiresAdmin() {
	if (!this.isAdmin()) throw AccessDeniedException("Requires ADMIN role")
}

fun PasswordEncoder.getHashFrom(password: String): String = encode(password)!!

fun <T : Any> Optional<T>.orNotFound(): T = orElseThrow { NotFoundException() }

//TODO: same with success?
