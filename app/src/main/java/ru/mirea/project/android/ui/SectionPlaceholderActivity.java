package ru.mirea.project.android.ui;

import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import ru.mirea.project.android.R;

public final class SectionPlaceholderActivity extends AppCompatActivity {
    public static final String EXTRA_TITLE = "section_title";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView message = new TextView(this);
        message.setText(getIntent().getStringExtra(EXTRA_TITLE));
        message.setTextSize(22);
        message.setPadding(32, 32, 32, 32);
        setContentView(message);
    }
}
