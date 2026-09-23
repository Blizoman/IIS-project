package vut.iis.xpruzir00.config

import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication

fun Authentication.isAdmin(): Boolean = authorities.any { it.authority == "ROLE_ADMIN" }

fun Authentication.requiresAdmin() {
	if (!this.isAdmin()) throw AccessDeniedException("Requires ADMIN role")
}
