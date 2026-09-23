package vut.iis.xpruzir00.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig {
	@Bean
	fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()
	
	@Bean
	fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
		http
			.authorizeHttpRequests { req ->
				req
					/** ADMIN only */
					.requestMatchers(
						"...",
					).access { auth, _ -> AuthorizationDecision(auth.get().isAdmin()) }
					/** PUBLIC */
					.requestMatchers(
						ApiUrls.Miscs.PING,
					).permitAll()
					/** Required logged in user */
					.anyRequest().authenticated()
			}
		
		return http.build()
	}
}
