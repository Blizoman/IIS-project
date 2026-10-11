package vut.iis.xpruzir00.sections.participant

import jakarta.persistence.CheckConstraint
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
import jakarta.persistence.UniqueConstraint
import vut.iis.xpruzir00.sections.team.Team
import vut.iis.xpruzir00.sections.tournament.Tournament
import vut.iis.xpruzir00.sections.user.User
import vut.iis.xpruzir00.states.ApprovedState
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(
	name = "participant",
	check = [CheckConstraint(constraint = "(id_user IS NULL) <> (id_team IS NULL)")],
	uniqueConstraints = [
		UniqueConstraint(columnNames = ["id_tournament", "id_user"]),
		UniqueConstraint(columnNames = ["id_tournament", "id_team"]),
	],
)
class Participant(
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	val id: UUID? = null,
	
	@ManyToOne(optional = false)
	@JoinColumn(name = "id_tournament", nullable = false)
	val tournament: Tournament,
	
	@ManyToOne
	@JoinColumn(name = "id_user")
	val user: User? = null,
	
	@ManyToOne
	@JoinColumn(name = "id_team")
	val team: Team? = null,
	
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	var approvedState: ApprovedState = ApprovedState.PENDING,
	
	@Column(nullable = false)
	var disqualified: Boolean = false,
	
	@Column(nullable = false)
	val joinedDate: LocalDateTime = LocalDateTime.now(),
)
