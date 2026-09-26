package vut.iis.xpruzir00.sections.match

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
import vut.iis.xpruzir00.config.EventState
import vut.iis.xpruzir00.sections.tournament.Tournament
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "match", indexes = [Index(columnList = "id_tournament")])
class Match(
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	val id: UUID? = null,

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	var state: EventState,
	
	@Column(nullable = false)
	val round: Int,
	
	@Column(nullable = false)
	val orderInRound: Int,

	var startDate: LocalDateTime?,
	
	var endDate: LocalDateTime?,
	
	@ManyToOne(optional = false)
	@JoinColumn(name = "id_tournament", nullable = false)
	val tournament: Tournament,
)
