package vut.iis.xpruzir00.helpers

import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import java.util.Base64
import kotlin.reflect.KClass

private const val MAX_BYTES = 2 * 1024 * 1024L

/** Limits a base64-encoded field to decode to at most 2 MB */
@Target(AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [ImageMax2MBBase64Validator::class])
annotation class ImageMax2MBBase64(
	val message: String = "cannot be larger than 2 MB",
	val groups: Array<KClass<*>> = [],
	val payload: Array<KClass<out Payload>> = [],
)

class ImageMax2MBBase64Validator : ConstraintValidator<ImageMax2MBBase64, String?> {
	override fun isValid(
		value: String?,
		context: ConstraintValidatorContext,
	): Boolean {
		if (value == null) return true

		return try {
			Base64.getDecoder().decode(value).size <= MAX_BYTES
		} catch (_: IllegalArgumentException) {
			false
		}
	}
}
