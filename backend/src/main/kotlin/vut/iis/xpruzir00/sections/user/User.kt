package vut.iis.xpruzir00.sections.user

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import vut.iis.xpruzir00.config.ColumnMaxSize
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "users")
class User(
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	val id: UUID? = null,
	
	@Column(nullable = false, unique = true, length = ColumnMaxSize.User.NICKNAME)
	var nickname: String,
	
	@Column(nullable = false)
	var dateOfBirth: LocalDateTime,
	
	@Column(nullable = false, unique = true, length = ColumnMaxSize.User.EMAIL)
	var email: String,
	
	@Column(nullable = false, length = ColumnMaxSize.User.PASSWORD)
	var password: String,
	
	@Column(nullable = false)
	var isAdmin: Boolean = false,
	
	@Column(nullable = false)
	var isActive: Boolean = true,
	
	@Column(nullable = false)
	val regDate: LocalDateTime = LocalDateTime.now(),
)
