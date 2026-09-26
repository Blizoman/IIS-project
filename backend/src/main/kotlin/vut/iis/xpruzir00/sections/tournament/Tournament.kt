package vut.iis.xpruzir00.sections.tournament

import jakarta.persistence.CheckConstraint
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import vut.iis.xpruzir00.endpointsConfig.ColumnMaxSize
import vut.iis.xpruzir00.endpointsConfig.ColumnMinSize
import vut.iis.xpruzir00.sections.user.User
import vut.iis.xpruzir00.states.ApprovedState
import vut.iis.xpruzir00.states.EventState
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(
	name = "tournament",
	indexes = [Index(columnList = "id_creator"), Index(columnList = "state")],
	check = [
		CheckConstraint(
			constraint = "(participant_type = 'SOLO' AND people_in_team IS NULL) OR " +
				"(participant_type = 'TEAM' AND people_in_team BETWEEN " +
				"${ColumnMinSize.Tournament.PEOPLE_IN_TEAM_MIN} AND " +
				"${ColumnMaxSize.Tournament.PEOPLE_IN_TEAM_MAX})",
		),
	],
)
class Tournament(
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	val id: UUID? = null,
	
	@Column(nullable = false, length = ColumnMaxSize.Tournament.TITLE)
	var title: String,

	@Column(nullable = false, length = ColumnMaxSize.Tournament.SPORT)
	val sport: String,

	@Column(length = ColumnMaxSize.Tournament.DESCRIPTION)
	var description: String?,

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	val participantType: ParticipantType,
	
	@Column
	val peopleInTeam: Int? = null,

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
	
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	var state: EventState = EventState.NOT_STARTED,
)
