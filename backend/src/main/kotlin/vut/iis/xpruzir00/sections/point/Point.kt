package vut.iis.xpruzir00.sections.point

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinColumns
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import vut.iis.xpruzir00.sections.matchparticipant.MatchParticipant
import vut.iis.xpruzir00.sections.user.User
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(
	name = "point",
	indexes = [
		Index(columnList = "scored_by"),
		Index(columnList = "id_match, id_participant"),
	],
)
class Point(
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	val id: UUID? = null,
	
	@Column(nullable = false)
	val dateTime: LocalDateTime = LocalDateTime.now(),
	
	@Column(nullable = false)
	val value: Int,
	
	@ManyToOne(optional = false)
	@JoinColumns(
		JoinColumn(name = "id_match", referencedColumnName = "id_match"),
		JoinColumn(name = "id_participant", referencedColumnName = "id_participant"),
	)
	val matchParticipant: MatchParticipant,
	
	@ManyToOne(optional = false)
	@JoinColumn(name = "scored_by", nullable = false)
	val scoredBy: User,
)
