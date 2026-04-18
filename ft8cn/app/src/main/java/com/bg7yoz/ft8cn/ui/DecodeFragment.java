package com.bg7yoz.ft8cn.ui;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ToggleButton;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bg7yoz.ft8cn.Ft8Message;
import com.bg7yoz.ft8cn.GeneralVariables;
import com.bg7yoz.ft8cn.MainViewModel;
import com.bg7yoz.ft8cn.R;
import com.bg7yoz.ft8cn.timer.UtcTimer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

public class DecodeFragment extends Fragment {

    private MainViewModel mainViewModel;
    private RecyclerView decodeRecyclerView;
    private DecodeAdapter decodeAdapter;
    private final ArrayList<Ft8Message> filteredMessages = new ArrayList<>();

    private RecyclerView freqRecyclerView;
    private FreqActivityAdapter freqAdapter;
    private final ArrayList<FreqActivityAdapter.FreqEntry> freqEntries = new ArrayList<>();

    private boolean filterActive = true;
    private boolean freqPanelExpanded = false;

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        mainViewModel = MainViewModel.getInstance(this);
        View root = inflater.inflate(R.layout.fragment_decode, container, false);

        decodeRecyclerView = root.findViewById(R.id.decodeRecyclerView);
        decodeAdapter = new DecodeAdapter(requireContext(), filteredMessages);
        decodeRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        decodeRecyclerView.setAdapter(decodeAdapter);

        // Freq activity panel
        freqRecyclerView = root.findViewById(R.id.freqActivityRecyclerView);
        freqAdapter = new FreqActivityAdapter(freqEntries);
        freqRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        freqRecyclerView.setAdapter(freqAdapter);
        freqRecyclerView.setNestedScrollingEnabled(false);

        applyFilter();
        decodeAdapter.notifyDataSetChanged();
        scrollToBottom();

        setupToolbar(root);
        setupFilterBar(root);
        setupFreqPanel(root);
        setupObservers(root);

        // Tap a message → focus callsign & navigate to QSO tab
        decodeAdapter.setOnItemTapListener(msg -> {
            String callsign = msg.getCallsignFrom();
            if (callsign != null && !callsign.isEmpty() && !callsign.contains("...")) {
                mainViewModel.mutableFocusedCallsign.setValue(callsign);
                Navigation.findNavController(requireView()).navigate(R.id.menu_nav_qso);
            }
        });

        return root;
    }

    private void setupToolbar(View root) {
        root.findViewById(R.id.decodeMicButton).setOnClickListener(v -> {
            if (mainViewModel.hamRecorder.isRunning()) {
                mainViewModel.hamRecorder.stopRecord();
                mainViewModel.ft8TransmitSignal.setActivated(false);
            } else {
                mainViewModel.hamRecorder.startRecord();
            }
        });

        root.findViewById(R.id.decodeClearButton).setOnClickListener(v -> {
            mainViewModel.clearFt8MessageList();
            filteredMessages.clear();
            decodeAdapter.notifyDataSetChanged();
            mainViewModel.mutable_Decoded_Counter.setValue(0);
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void setupFilterBar(View root) {
        ToggleButton filterToggle = root.findViewById(R.id.decodeFilterToggle);
        filterToggle.setChecked(filterActive);
        filterToggle.setOnCheckedChangeListener((btn, checked) -> {
            filterActive = checked;
            applyFilter();
            decodeAdapter.notifyDataSetChanged();
            scrollToBottom();
        });
    }

    private void setupFreqPanel(View root) {
        ImageView expandIcon = root.findViewById(R.id.freqActivityExpandIcon);
        root.findViewById(R.id.freqActivityHeader).setOnClickListener(v -> {
            freqPanelExpanded = !freqPanelExpanded;
            freqRecyclerView.setVisibility(freqPanelExpanded ? View.VISIBLE : View.GONE);
            expandIcon.setRotation(freqPanelExpanded ? 0f : 180f);
            if (freqPanelExpanded) updateFreqActivity();
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void setupObservers(View root) {
        TextView utcView = root.findViewById(R.id.decodeUtcTextView);
        TextView gridView = root.findViewById(R.id.decodeGridTextView);
        TextView statusView = root.findViewById(R.id.decodeStatusTextView);

        mainViewModel.timerSec.observe(getViewLifecycleOwner(), t ->
                utcView.setText(UtcTimer.getTimeStr(t)));

        GeneralVariables.mutableMyMaidenheadGrid.observe(getViewLifecycleOwner(), grid ->
                gridView.setText(grid));

        mainViewModel.mutableFt8MessageList.observe(getViewLifecycleOwner(), msgs -> {
            applyFilter();
            decodeAdapter.notifyDataSetChanged();
            scrollToBottom();
            if (freqPanelExpanded) updateFreqActivity();
        });

        mainViewModel.mutable_Decoded_Counter.observe(getViewLifecycleOwner(), count -> {
            @SuppressLint("DefaultLocale")
            String text = String.format(
                    GeneralVariables.getStringFromResource(R.string.message_count_count),
                    mainViewModel.currentDecodeCount, mainViewModel.ft8Messages.size());
            statusView.setText(text);
        });

        mainViewModel.mutableIsRecording.observe(getViewLifecycleOwner(), recording -> {
            android.widget.ImageButton micBtn = root.findViewById(R.id.decodeMicButton);
            if (recording) {
                micBtn.setImageResource(R.drawable.ic_baseline_mic_red_48);
                micBtn.setAnimation(AnimationUtils.loadAnimation(getContext(), R.anim.view_blink));
            } else {
                micBtn.setAnimation(null);
                micBtn.setImageResource(mainViewModel.hamRecorder.isRunning()
                        ? R.drawable.ic_baseline_mic_48
                        : R.drawable.ic_baseline_mic_off_48);
            }
        });
    }

    private void applyFilter() {
        filteredMessages.clear();
        for (Ft8Message msg : mainViewModel.ft8Messages) {
            if (!filterActive
                    || msg.checkIsCQ()
                    || GeneralVariables.checkIsMyCallsign(msg.callsignFrom)
                    || GeneralVariables.checkIsMyCallsign(msg.callsignTo)) {
                filteredMessages.add(msg);
            }
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private void updateFreqActivity() {
        // Group messages by 50 Hz buckets, count occurrences
        Map<Integer, Integer> buckets = new TreeMap<>();
        for (Ft8Message msg : mainViewModel.ft8Messages) {
            if (msg.freq_hz > 0.01f) {
                int bucket = (Math.round(msg.freq_hz / 50)) * 50;
                buckets.merge(bucket, 1, Integer::sum);
            }
        }
        // Sort by count descending, take top 10
        freqEntries.clear();
        buckets.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(10)
                .forEach(e -> freqEntries.add(new FreqActivityAdapter.FreqEntry(e.getKey(), e.getValue())));
        freqAdapter.notifyDataSetChanged();
    }

    private void scrollToBottom() {
        int count = decodeAdapter.getItemCount();
        if (count > 0) decodeRecyclerView.scrollToPosition(count - 1);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
}
