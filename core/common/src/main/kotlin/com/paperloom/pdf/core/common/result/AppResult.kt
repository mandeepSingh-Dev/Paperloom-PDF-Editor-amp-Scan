/**
 * Result type returned by every repository and use case (`core:common`, P2.1, ADR-006).
 *
 * Repositories never throw across layer boundaries: they return [AppResult.Success] or
 * [AppResult.Failure] carrying an [AppError]. ViewModels branch on it with `when` or the helpers
 * below and turn failures into a `UiMessage` (core:ui).
 */
package com.paperloom.pdf.core.common.result

import com.paperloom.pdf.core.common.error.AppError

/** Outcome of an operation: a value or an [AppError]. */
sealed interface AppResult<out T> {

    /** The operation succeeded with [value]. */
    data class Success<out T>(val value: T) : AppResult<T>

    /** The operation failed with [error]. */
    data class Failure(val error: AppError) : AppResult<Nothing>
}

/** The value if this is a success, otherwise null. */
fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.value

/** The error if this is a failure, otherwise null. */
fun <T> AppResult<T>.errorOrNull(): AppError? = (this as? AppResult.Failure)?.error

/** Transforms a success value; failures pass through unchanged. */
inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Failure -> this
}

/** Chains another operation that can itself fail; the first failure wins. */
inline fun <T, R> AppResult<T>.flatMap(transform: (T) -> AppResult<R>): AppResult<R> = when (this) {
    is AppResult.Success -> transform(value)
    is AppResult.Failure -> this
}

/** Runs [action] on success and returns this result unchanged (for chaining). */
inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(value)
    return this
}

/** Runs [action] on failure and returns this result unchanged (for chaining). */
inline fun <T> AppResult<T>.onFailure(action: (AppError) -> Unit): AppResult<T> {
    if (this is AppResult.Failure) action(error)
    return this
}

/** Reduces both cases to one value. */
inline fun <T, R> AppResult<T>.fold(onSuccess: (T) -> R, onFailure: (AppError) -> R): R = when (this) {
    is AppResult.Success -> onSuccess(value)
    is AppResult.Failure -> onFailure(error)
}
