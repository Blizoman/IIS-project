package vut.iis.xpruzir00.sections.teammember

import org.springframework.data.jpa.repository.JpaRepository

interface TeamMemberRepository : JpaRepository<TeamMember, TeamMemberId>
