package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import ru.mirea.project.android.R;
import ru.mirea.project.android.security.SessionManager;

public abstract class AdminOnlyActivity extends AppCompatActivity {
    protected boolean requireAdmin() {
        SessionManager sessionManager = SessionManager.getInstance(getApplicationContext());
        if (sessionManager.isLoggedIn() && sessionManager.hasRole("ADMIN")) {
            return true;
        }

        Toast.makeText(this, R.string.admin_access_denied, Toast.LENGTH_SHORT).show();
        finish();
        return false;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
}
