package vut.iis.xpruzir00.sections.tournament

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import vut.iis.xpruzir00.config.ApprovedState
import vut.iis.xpruzir00.config.ColumnMaxSize
import vut.iis.xpruzir00.sections.user.User
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "tournament")
class Tournament(
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	val id: UUID? = null,
	
	@Column(nullable = false, length = ColumnMaxSize.Tournament.SPORT)
	val sport: String,
	
	@Column(length = ColumnMaxSize.Tournament.DESCRIPTION)
	var description: String?,
	
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	val participantType: ParticipantType,
	
	@Column(nullable = false)
	var startDate: LocalDateTime,
	
	@Column(nullable = false)
	var endDate: LocalDateTime,
	
	@Column(nullable = false, length = ColumnMaxSize.Tournament.PRIZE)
	var prize: String,
	
	@ManyToOne(optional = false)
	@JoinColumn(name = "id_creator", nullable = false)
	val creator: User,
	
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	var approvedState: ApprovedState = ApprovedState.PENDING,
)
