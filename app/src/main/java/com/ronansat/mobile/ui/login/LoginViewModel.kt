package com.ronansat.mobile.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.ui.common.Event
import kotlinx.coroutines.launch

/**
 * Login screen ViewModel.
 * Syllabus: Ch8 UI architecture
 */
class LoginViewModel(private val container: AppContainer) : ViewModel() {
    val name = MutableLiveData<String>("")
    val email = MutableLiveData<String>("")
    private val _navigate = MutableLiveData<Event<Unit>>()
    val navigate: LiveData<Event<Unit>> = _navigate

    fun submit(rememberMe: Boolean) {
        viewModelScope.launch {
            container.session.save(name.value.orEmpty().trim(), email.value.orEmpty().trim(), rememberMe)
            _navigate.value = Event(Unit)
        }
    }
}
