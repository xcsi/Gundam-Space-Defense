package com.example.gundam;

import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * How to Play. Four tabs; each tab swaps in a HelpTopicFragment created with
 * a different argument (dynamic fragments, Lab 7).
 */
public class HelpActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScreenUtils.enterImmersive(this);
        setContentView(R.layout.activity_help);
        ScreenUtils.padForCutout(findViewById(R.id.content));
        ((TextView) findViewById(R.id.header_title)).setText(R.string.how_to_play);
        findViewById(R.id.button_back).setOnClickListener(v -> finish());

        RadioGroup tabs = findViewById(R.id.group_tabs);
        tabs.setOnCheckedChangeListener((group, checkedId) -> showTopic(topicFor(checkedId)));
        if (savedInstanceState == null) {
            // After a rotation the FragmentManager restores the visible fragment itself.
            tabs.check(R.id.tab_controls);
        }
    }

    private void showTopic(int topic) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.help_container, HelpTopicFragment.newInstance(topic))
                .commit();
    }

    private static int topicFor(int tabId) {
        if (tabId == R.id.tab_enemies) {
            return HelpTopicFragment.TOPIC_ENEMIES;
        }
        if (tabId == R.id.tab_pickups) {
            return HelpTopicFragment.TOPIC_PICKUPS;
        }
        if (tabId == R.id.tab_levels) {
            return HelpTopicFragment.TOPIC_LEVELS;
        }
        return HelpTopicFragment.TOPIC_CONTROLS;
    }

    @Override
    protected void onResume() {
        super.onResume();
        ScreenUtils.enterImmersive(this);
    }
}
