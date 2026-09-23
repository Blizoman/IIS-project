package vut.iis.xpruzir00.sections.point

import org.springframework.web.bind.annotation.RestController

@RestController
class PointController(
	private val pointRepository: PointRepository,
) {
}
