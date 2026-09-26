package vut.iis.xpruzir00.sections.team

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import vut.iis.xpruzir00.endpointsConfig.ColumnMaxSize
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "team", indexes = [Index(columnList = "is_active")])
class Team(
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	val id: UUID? = null,
	
	@Column(nullable = false, length = ColumnMaxSize.Team.NAME)
	var name: String,
	
	@Column(columnDefinition = "TEXT")
	var logo: String? = null,
	
	@Column(nullable = false)
	val creationDate: LocalDateTime = LocalDateTime.now(),
	
	@Column(nullable = false)
	var isActive: Boolean = true,
)
