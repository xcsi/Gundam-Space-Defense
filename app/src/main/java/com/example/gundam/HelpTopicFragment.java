package com.example.gundam;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** One page of How to Play. The topic arrives as a fragment argument. */
public class HelpTopicFragment extends Fragment {

    static final int TOPIC_CONTROLS = 0;
    static final int TOPIC_ENEMIES = 1;
    static final int TOPIC_PICKUPS = 2;
    static final int TOPIC_LEVELS = 3;

    private static final String ARG_TOPIC = "topic";
    private static final int[] LAYOUTS = {
            R.layout.fragment_help_controls,
            R.layout.fragment_help_enemies,
            R.layout.fragment_help_pickups,
            R.layout.fragment_help_scoring
    };

    /** Fragments are created through a factory method so the argument survives rotation. */
    public static HelpTopicFragment newInstance(int topic) {
        Bundle args = new Bundle();
        args.putInt(ARG_TOPIC, topic);
        HelpTopicFragment fragment = new HelpTopicFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        int topic = getArguments() == null ? TOPIC_CONTROLS : getArguments().getInt(ARG_TOPIC);
        return inflater.inflate(LAYOUTS[topic], container, false);
    }
}
