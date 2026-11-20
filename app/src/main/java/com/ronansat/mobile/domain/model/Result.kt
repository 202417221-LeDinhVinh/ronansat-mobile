package com.ronansat.mobile.domain.model

/**
 * A minimal success/failure result type with functional helpers.
 * Syllabus: Ch3 Classes and objects
 */
sealed class Result<out T> {
    data class Success<T>(val value: T) : Result<T>()
    data class Failure(val error: Throwable) : Result<Nothing>()
}

/**
 * Transforms a successful value while leaving a failure untouched.
 * Syllabus: Ch2 Kotlin functions
 */
inline fun <T, R> Result<T>.map(transform: (T) -> R): Result<R> = when (this) {
    is Result.Success -> Result.Success(transform(value))
    is Result.Failure -> this
}

/**
 * Runs an action only when the result is a success.
 * Syllabus: Ch2 Kotlin functions
 */
inline fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) action(value)
    return this
}

/**
 * Runs an action only when the result is a failure.
 * Syllabus: Ch2 Kotlin functions
 */
inline fun <T> Result<T>.onFailure(action: (Throwable) -> Unit): Result<T> {
    if (this is Result.Failure) action(error)
    return this
}

/**
 * Returns the value of a success or null for a failure.
 * Syllabus: Ch2 Kotlin functions
 */
fun <T> Result<T>.getOrNull(): T? = (this as? Result.Success)?.value

/**
 * Returns the value of a success or the supplied fallback for a failure.
 * Syllabus: Ch2 Kotlin functions
 */
fun <T> Result<T>.getOrDefault(default: T): T = when (this) {
    is Result.Success -> value
    is Result.Failure -> default
}

/**
 * Runs a block and captures its outcome as a [Result].
 * Syllabus: Ch2 Kotlin functions
 */
inline fun <T> resultOf(block: () -> T): Result<T> = try {
    Result.Success(block())
} catch (throwable: Throwable) {
    Result.Failure(throwable)
}
