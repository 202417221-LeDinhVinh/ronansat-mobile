package com.ronansat.mobile.ui.login

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.inputmethod.EditorInfo
import com.ronansat.mobile.R
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.ronansat.mobile.RonanSatApp
import kotlinx.coroutines.launch
import com.ronansat.mobile.databinding.ActivityLoginBinding
import com.ronansat.mobile.domain.LoginValidator
import com.ronansat.mobile.ui.MainActivity
import com.ronansat.mobile.ui.common.LifecycleLoggingActivity

/**
 * Local-only sign-in form with live validation and a remember-me option.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
 */
class LoginActivity : LifecycleLoggingActivity() {

    private lateinit var binding: ActivityLoginBinding
    private var submitAttempted = false

    private val viewModel: LoginViewModel by viewModels {
        com.ronansat.mobile.ui.common.RonanSatViewModelFactory((application as RonanSatApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel
        setContentView(binding.root)

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(text: Editable?) = updateValidation()
        }
        binding.inputName.addTextChangedListener(watcher)
        binding.inputEmail.addTextChangedListener(watcher)
        binding.inputEmail.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE && binding.buttonContinue.isEnabled) {
                submit()
                true
            } else {
                false
            }
        }

        binding.buttonContinue.setOnClickListener { submit() }
        updateValidation()
    }

    private fun updateValidation() {
        val name = binding.inputName.text?.toString().orEmpty()
        val email = binding.inputEmail.text?.toString().orEmpty()
        val result = LoginValidator.validate(name, email)

        binding.nameLayout.error =
            if (!result.isNameValid && (submitAttempted || name.isNotEmpty())) {
                getString(R.string.login_name_required)
            } else {
                null
            }
        binding.emailLayout.error =
            if (!result.isEmailValid && (submitAttempted || email.isNotEmpty())) {
                getString(R.string.login_email_invalid)
            } else {
                null
            }
        binding.buttonContinue.isEnabled = result.isValid
    }

    private fun submit() {
        submitAttempted = true
        val name = binding.inputName.text?.toString().orEmpty()
        val email = binding.inputEmail.text?.toString().orEmpty()
        val result = LoginValidator.validate(name, email)
        if (!result.isValid) {
            updateValidation()
            return
        }

        val session = (application as RonanSatApp).container.session
        lifecycleScope.launch {
            session.save(
                displayName = name.trim(),
                email = email.trim(),
                rememberMe = binding.checkRemember.isChecked,
            )

            val intent = Intent(this@LoginActivity, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_DISPLAY_NAME, name.trim())
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }
    }
}
