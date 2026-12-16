package com.homexa.app.screens;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.homexa.app.R;
import com.homexa.app.data.UserStore;
import com.homexa.app.models.User;
import com.homexa.app.utils.NavigationHelper;
import com.homexa.app.utils.PasswordHelper;
import com.homexa.app.utils.SessionManager;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Login screen.
 * Checks the email and password against the SQLite database.
 * The layout (activity_login.xml) is not changed.
 */
public class LoginActivity extends AppCompatActivity {

    private EditText editEmail;
    private EditText editPassword;
    private CheckBox checkRememberMe;
    private MaterialButton buttonSignIn;

    private UserStore userStore;
    private SessionManager sessionManager;

    // Password checking is slow on purpose, so it runs on a background thread.
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        // If the user ticked "Remember me" last time, skip the login screen.
        if (sessionManager.isLoggedIn() && sessionManager.isRememberMe()) {
            NavigationHelper.openHome(this);
            return;
        }

        // Otherwise make sure nobody stays logged in while the login screen is shown.
        sessionManager.logout();

        setContentView(R.layout.activity_login);

        editEmail = findViewById(R.id.editLoginEmail);
        editPassword = findViewById(R.id.editLoginPassword);
        checkRememberMe = findViewById(R.id.checkboxRememberMe);
        buttonSignIn = findViewById(R.id.buttonSignIn);

        userStore = new UserStore(this);

        // A click listener also makes the button tappable (the XML said clickable="false").
        buttonSignIn.setOnClickListener(v -> attemptLogin());

        findViewById(R.id.textCreateAccount).setOnClickListener(v ->
                NavigationHelper.openSignup(this));

        findViewById(R.id.textForgotPassword).setOnClickListener(v ->
                Toast.makeText(this, R.string.login_forgot_password_coming_soon,
                        Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // ------------------------------------------------------------------
    // Step 1: read and validate what the user typed
    // ------------------------------------------------------------------

    private void attemptLogin() {
        // Same cleaning as Signup, so the email matches the saved one.
        final String email = editEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        // Passwords are not trimmed (same as Signup).
        final String password = editPassword.getText().toString();
        final boolean rememberMe = checkRememberMe.isChecked();

        if (email.isEmpty()) {
            showError(editEmail, R.string.login_error_email_required);
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError(editEmail, R.string.login_error_email_invalid);
            return;
        }
        if (password.isEmpty()) {
            showError(editPassword, R.string.login_error_password_required);
            return;
        }

        checkCredentialsInBackground(email, password, rememberMe);
    }

    private void showError(EditText field, int messageResId) {
        field.setError(getString(messageResId));
        field.requestFocus();
    }

    // ------------------------------------------------------------------
    // Step 2: look up the user and check the password
    // ------------------------------------------------------------------

    private void checkCredentialsInBackground(String email, String password, boolean rememberMe) {
        // Stop double taps while we check.
        buttonSignIn.setEnabled(false);

        executor.execute(() -> {
            try {
                User user = userStore.findByEmail(email);
                boolean passwordCorrect;

                if (user == null) {
                    // No such email. We still do the same slow hashing work, so the
                    // response time does not reveal whether the email exists.
                    PasswordHelper.hashPassword(password, PasswordHelper.generateSalt());
                    passwordCorrect = false;
                } else {
                    // Hash the typed password with the SAME method and the user's own salt,
                    // then compare it with the saved hash.
                    passwordCorrect = PasswordHelper.verifyPassword(
                            password, user.getPasswordHash(), user.getPasswordSalt());
                }

                if (passwordCorrect) {
                    runOnUiThread(() -> onLoginSuccess(user, rememberMe));
                } else {
                    runOnUiThread(this::onWrongCredentials);
                }
            } catch (Exception e) {
                runOnUiThread(this::onLoginError);
            }
        });
    }

    // ------------------------------------------------------------------
    // Step 3: show the result (these run on the main screen thread)
    // ------------------------------------------------------------------

    private void onWrongCredentials() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        buttonSignIn.setEnabled(true);
        // One message for both "wrong email" and "wrong password".
        // This does not tell a hacker which one was wrong.
        editPassword.setText("");
        showError(editPassword, R.string.login_error_invalid_credentials);
    }

    private void onLoginError() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        buttonSignIn.setEnabled(true);
        Toast.makeText(this, R.string.login_error_generic, Toast.LENGTH_LONG).show();
    }

    private void onLoginSuccess(User user, boolean rememberMe) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        // Remember who is logged in.
        sessionManager.saveLogin(user.getId(), user.getFullName(), rememberMe);
        Toast.makeText(this,
                getString(R.string.login_success_welcome, user.getFullName()),
                Toast.LENGTH_SHORT).show();
        NavigationHelper.openHome(this);
    }
}
