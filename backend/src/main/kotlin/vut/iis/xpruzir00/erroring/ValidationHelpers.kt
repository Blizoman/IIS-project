package vut.iis.xpruzir00.erroring


/** Whole string must consist of non-white space chars */
object NoSpaces {
	const val REGEX = "^\\S*$"
	const val MESSAGE = "Cannot contain spaces"
}

/** Cannot start neither end with space */
object NotBlankEdges {
	const val REGEX = "^\\S(.*\\S)?$"
	const val MESSAGE = "Cannot start neither end with space"
}
