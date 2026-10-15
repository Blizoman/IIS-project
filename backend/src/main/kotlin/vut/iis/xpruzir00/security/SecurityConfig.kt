package vut.iis.xpruzir00.security

import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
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
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import vut.iis.xpruzir00.endpointsConfig.ApiUrls

@Configuration
@EnableWebSecurity
class SecurityConfig(
	@Value($$"${app.cors.allowed-origin}") private val allowedOrigin: String,
) {
	@Bean
	fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

	@Bean
	fun authenticationManager(config: AuthenticationConfiguration): AuthenticationManager =
		config.authenticationManager

	@Bean
	fun securityContextRepository(): SecurityContextRepository = HttpSessionSecurityContextRepository()
	
	@Bean
	fun corsConfigurationSource(): CorsConfigurationSource {
		val configuration = CorsConfiguration()
		configuration.allowedOrigins = listOf(allowedOrigin)
		configuration.allowedMethods = listOf("GET", "POST", "PUT", "DELETE")
		configuration.allowedHeaders = listOf("*")
		configuration.allowCredentials = true
		
		val source = UrlBasedCorsConfigurationSource()
		source.registerCorsConfiguration("/**", configuration)
		
		return source
	}

	@Bean
	fun securityFilterChain(http: HttpSecurity): SecurityFilterChain = http
		.cors { it.configurationSource(corsConfigurationSource()) }
		.csrf { it.disable() }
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
					/* ...patterns = */
					"${ApiUrls.UserAsAdmin.BASE}/**",
					ApiUrls.Tournament.APPROVE,
					ApiUrls.Tournament.REJECT,
				).access { auth, _ -> AuthorizationDecision(auth.get().isAdmin()) }
				/** Explicitly AUTHENTICATED - would match public endpoints */
				.requestMatchers(
					/* method = */
					HttpMethod.GET,
					/* ...patterns = */
					ApiUrls.User.ME,
					ApiUrls.User.GET_ALL,
					ApiUrls.Match.MINE,
					ApiUrls.Tournament.MINE_PARTICIPATED,
					ApiUrls.Tournament.MINE_CREATED,
				).authenticated()
				/** PUBLIC */
				.requestMatchers(
					/* ...patterns = */
					ApiUrls.Miscs.PING,
					ApiUrls.User.PING_LOGGED_IN,
					ApiUrls.User.LOGIN,
					ApiUrls.User.REGISTER,
				).permitAll()
				.requestMatchers(
					/* method = */
					HttpMethod.GET,
					/* ...patterns = */
					ApiUrls.User.GET_BY_ID,
					ApiUrls.User.TEAMS,
					ApiUrls.User.TOURNAMENTS_AS_PLAYER,
					ApiUrls.User.TOURNAMENTS_CREATED,
					ApiUrls.User.MATCHES,
					ApiUrls.Tournament.GET_ALL,
					ApiUrls.Tournament.GET_BY_ID,
					ApiUrls.Tournament.MATCHES,
					ApiUrls.Participant.GET_ALL,
					ApiUrls.Team.GET_ALL,
					ApiUrls.Team.GET_BY_ID,
					ApiUrls.TeamMember.GET_ALL_TEAM_MEMBERS,
					ApiUrls.Match.GET_ALL,
					ApiUrls.Match.GET_BY_ID,
					ApiUrls.Match.PARTICIPANTS,
					ApiUrls.Point.ALL_POINTS,
					ApiUrls.Point.TEAM_SCORE,
					ApiUrls.Point.TEAM_POINTS,
					ApiUrls.Point.USER_RECORDED,
				).permitAll()
				/** Others - required logged in user */
				.anyRequest().authenticated()
		}
		.build()
}
