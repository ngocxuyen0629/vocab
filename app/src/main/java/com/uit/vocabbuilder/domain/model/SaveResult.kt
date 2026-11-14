package com.uit.vocabbuilder.domain.model

sealed interface SaveResult {
    data object Saved : SaveResult
    data object AlreadyExists : SaveResult
    data object Failed : SaveResult
}
