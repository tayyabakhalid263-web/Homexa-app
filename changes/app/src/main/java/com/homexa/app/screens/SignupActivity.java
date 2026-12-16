package com.homexa.app.screens;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.homexa.app.R;
import com.homexa.app.data.UserStore;
import com.homexa.app.utils.NavigationHelper;
import com.homexa.app.utils.PasswordHelper;
import com.homexa.app.utils.SessionManager;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Signup screen.
 * Checks what the user typed, then saves the new account in the SQLite database.
 * The layout (activity_signup.xml) is not changed.
 */
public class SignupActivity extends AppCompatActivity {

    private static final int MIN_NAME_LENGTH = 2;
    private static final int MIN_PASSWORD_LENGTH = 6;

    // Accepts: 03001234567  or  +923001234567  or  923001234567
    // (spaces and dashes are removed before this check)
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(03\\d{9}|\\+?923\\d{9})$");

    private EditText editName;
    private EditText editEmail;
    private EditText editPhone;
    private EditText editPassword;
    private EditText editConfirmPassword;
    private MaterialButton buttonCreateAccount;

    private UserStore userStore;

    // Password hashing and database work can take a moment.
    // We do it on a background thread so the screen never freezes.
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        editName = findViewById(R.id.editSignupName);
        editEmail = findViewById(R.id.editSignupEmail);
        editPhone = findViewById(R.id.editSignupPhone);
        editPassword = findViewById(R.id.editSignupPassword);
        editConfirmPassword = findViewById(R.id.editSignupConfirmPassword);
        buttonCreateAccount = findViewById(R.id.buttonCreateAccount);

        userStore = new UserStore(this);

        // Setting a click listener also makes the button tappable,
        // even though the XML had clickable="false". So the XML stays unchanged.
        buttonCreateAccount.setOnClickListener(v -> attemptSignup());

        // "Already have an account? Sign In" opens the Login screen.
        findViewById(R.id.textSignInLink).setOnClickListener(v ->
                NavigationHelper.openLogin(this));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // ------------------------------------------------------------------
    // Step 1: read and validate what the user typed
    // ------------------------------------------------------------------

    private void attemptSignup() {
        // trim() removes spaces at the start and end.
        final String name = editName.getText().toString().trim();
        // Emails are saved in lower case so "Ali@X.com" and "ali@x.com" are the same.
        final String email = editEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        // Remove spaces and dashes: "0300 1234567" becomes "03001234567".
        final String phone = editPhone.getText().toString().replaceAll("[\\s-]", "");
        // Passwords are NOT trimmed: a space can be a valid part of a password.
        final String password = editPassword.getText().toString();
        final String confirmPassword = editConfirmPassword.getText().toString();

        if (!isInputValid(name, email, phone, password, confirmPassword)) {
            return;
        }

        saveUserInBackground(name, email, phone, password);
    }

    /** Checks every field. Shows an error on the first wrong field and returns false. */
    private boolean isInputValid(String name, String email, String phone,
                                 String password, String confirmPassword) {
        if (name.isEmpty()) {
            return showError(editName, R.string.signup_error_name_required);
        }
        if (name.length() < MIN_NAME_LENGTH) {
            return showError(editName, R.string.signup_error_name_short);
        }
        if (email.isEmpty()) {
            return showError(editEmail, R.string.signup_error_email_required);
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return showError(editEmail, R.string.signup_error_email_invalid);
        }
        if (phone.isEmpty()) {
            return showError(editPhone, R.string.signup_error_phone_required);
        }
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            return showError(editPhone, R.string.signup_error_phone_invalid);
        }
        if (password.isEmpty()) {
            return showError(editPassword, R.string.signup_error_password_required);
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return showError(editPassword, R.string.signup_error_password_short);
        }
        if (confirmPassword.isEmpty()) {
            return showError(editConfirmPassword, R.string.signup_error_confirm_required);
        }
        if (!password.equals(confirmPassword)) {
            return showError(editConfirmPassword, R.string.signup_error_password_mismatch);
        }
        return true;
    }

    /** Shows a red error message on a field, moves the cursor there, and returns false. */
    private boolean showError(EditText field, int messageResId) {
        field.setError(getString(messageResId));
        field.requestFocus();
        return false;
    }

    // ------------------------------------------------------------------
    // Step 2: check the email, hash the password, save in the database
    // ------------------------------------------------------------------

    private void saveUserInBackground(String name, String email, String phone, String password) {
        // Stop the user from tapping the button twice.
        setLoading(true);

        executor.execute(() -> {
            try {
                // Is there already an account with this email?
                if (userStore.emailExists(email)) {
                    runOnUiThread(this::onEmailAlreadyExists);
                    return;
                }

                // Hash the password. The real password is never stored.
                String salt = PasswordHelper.generateSalt();
                String hash = PasswordHelper.hashPassword(password, salt);

                long userId = userStore.addUser(name, email, phone, hash, salt);

                if (userId == -1) {
                    // Saving failed. Maybe someone registered this same email a moment ago
                    // (the database blocks duplicates). If so, show the correct message.
                    if (userStore.emailExists(email)) {
                        runOnUiThread(this::onEmailAlreadyExists);
                    } else {
                        runOnUiThread(this::onSignupFailed);
                    }
                } else {
                    runOnUiThread(() -> onSignupSuccess(userId, name));
                }
            } catch (Exception e) {
                runOnUiThread(this::onSignupFailed);
            }
        });
    }

    // ------------------------------------------------------------------
    // Step 3: show the result (these run on the main screen thread)
    // ------------------------------------------------------------------

    private void onEmailAlreadyExists() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        setLoading(false);
        showError(editEmail, R.string.signup_error_email_exists);
    }

    private void onSignupFailed() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        setLoading(false);
        Toast.makeText(this, R.string.signup_error_generic, Toast.LENGTH_LONG).show();
    }

    private void onSignupSuccess(long userId, String name) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        // The new user is logged in straight away (without "Remember me").
        new SessionManager(this).saveLogin(userId, name, false);
        Toast.makeText(this, R.string.signup_success, Toast.LENGTH_LONG).show();
        // Go to the Home screen.
        NavigationHelper.openHome(this);
    }

    private void setLoading(boolean loading) {
        buttonCreateAccount.setEnabled(!loading);
    }
}
