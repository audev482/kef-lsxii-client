package com.kef.lsxii.api

/**
 * Exception thrown when the KEF speaker API returns an error.
 */
class KefApiException(
    /** Error message from the API. */
    override val message: String,
    /** Error name/code from the API (e.g., "CMAbstractWorker::invalidPath"). */
    val errorName: String = "",
    /** Error title from the API (e.g., "Error"). */
    val errorTitle: String = "",
    /** The underlying cause, if any. */
    override val cause: Throwable? = null
) : RuntimeException(message, cause) {

    override fun toString(): String =
        "KefApiException(name='$errorName', title='$errorTitle', message='$message')"
}

/**
 * Exception thrown when the speaker is unreachable or a network error occurs.
 */
class KefConnectionException(
    override val message: String,
    override val cause: Throwable? = null
) : RuntimeException(message, cause)
