package com.posely.designsystem.error

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.posely.core.error.AppError
import com.posely.core.error.AppErrorType
import com.posely.designsystem.R
import kotlinx.coroutines.flow.Flow

/**
 * Popup-tier error host: shows each error from [errors] in [hostState]
 * while STARTED. The screen owns the SnackbarHost that renders [hostState].
 */
@Composable
fun HandleAppErrors(errors: Flow<AppError>, hostState: SnackbarHostState) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val messages = AppErrorType.entries.associateWith { appErrorMessage(it) }
    LaunchedEffect(errors, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            errors.collect { error ->
                hostState.showSnackbar(error.serverMessage ?: messages.getValue(error.type))
            }
        }
    }
}

/** User-facing copy for an error type, in the app language. */
@Composable
fun appErrorMessage(type: AppErrorType): String = stringResource(
    when (type) {
        AppErrorType.NoNetwork -> R.string.error_no_network
        AppErrorType.Timeout -> R.string.error_timeout
        AppErrorType.NotFound -> R.string.error_not_found
        AppErrorType.UpdateRequired -> R.string.error_update_required
        AppErrorType.Storage -> R.string.error_storage
        AppErrorType.Tls,
        AppErrorType.Unauthorized,
        AppErrorType.Forbidden,
        AppErrorType.ServerError,
        AppErrorType.Generic,
        -> R.string.error_generic
    },
)
