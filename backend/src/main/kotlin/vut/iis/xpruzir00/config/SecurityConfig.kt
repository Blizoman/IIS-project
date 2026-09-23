package vut.iis.xpruzir00.config

import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository

@Configuration
@EnableWebSecurity
class SecurityConfig {
	@Bean
	fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()
	
	@Bean
	fun authenticationManager(config: AuthenticationConfiguration): AuthenticationManager =
		config.authenticationManager
	
	@Bean
	fun securityContextRepository(): SecurityContextRepository =
		HttpSessionSecurityContextRepository()
	
	// TODO: configure CORS for the Vue frontend origin once it exists
	@Bean
	fun securityFilterChain(http: HttpSecurity): SecurityFilterChain = http
		.logout { logout ->
			logout
				.logoutUrl(ApiUrls.User.LOGOUT)
				.deleteCookies("JSESSIONID")
				.logoutSuccessHandler { _, response, _ -> response.status = HttpServletResponse.SC_OK }
		}
		.authorizeHttpRequests { req ->
			req
				/** ADMIN only */
				.requestMatchers(
					"...",
				).access { auth, _ -> AuthorizationDecision(auth.get().isAdmin()) }
				/** PUBLIC */
				.requestMatchers(
					ApiUrls.Miscs.PING,
					ApiUrls.User.LOGIN,
					ApiUrls.User.REGISTER,
				).permitAll()
				/** Required logged in user */
				.anyRequest().authenticated()
		}
		.build()
}
