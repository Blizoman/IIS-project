package vut.iis.xpruzir00.sections.matchparticipant

import org.springframework.data.jpa.repository.JpaRepository

interface MatchParticipantRepository : JpaRepository<MatchParticipant, MatchParticipantId>
