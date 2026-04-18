package com.bg7yoz.ft8cn.ui;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bg7yoz.ft8cn.Ft8Message;
import com.bg7yoz.ft8cn.GeneralVariables;
import com.bg7yoz.ft8cn.MainViewModel;
import com.bg7yoz.ft8cn.R;

import java.util.ArrayList;
import java.util.Comparator;

public class QsoFragment extends Fragment {

    private MainViewModel mainViewModel;
    private RecyclerView qsoRecyclerView;
    private QsoAdapter qsoAdapter;
    private final ArrayList<Ft8Message> exchangeMessages = new ArrayList<>();

    private TextView callsignHeaderView;
    private TextView emptyView;
    private View actionsLayout;

    private String focusedCallsign = "";

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        mainViewModel = MainViewModel.getInstance(this);
        View root = inflater.inflate(R.layout.fragment_qso, container, false);

        callsignHeaderView = root.findViewById(R.id.qsoCallsignTextView);
        emptyView = root.findViewById(R.id.qsoEmptyTextView);
        qsoRecyclerView = root.findViewById(R.id.qsoRecyclerView);
        actionsLayout = root.findViewById(R.id.qsoActionsLayout);

        qsoAdapter = new QsoAdapter(requireContext(), exchangeMessages);
        qsoRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        qsoRecyclerView.setAdapter(qsoAdapter);

        setupActionButtons(root);
        setupObservers();

        return root;
    }

    private void setupObservers() {
        mainViewModel.mutableFocusedCallsign.observe(getViewLifecycleOwner(), callsign -> {
            focusedCallsign = callsign == null ? "" : callsign;
            updateHeader();
            rebuildExchange();
        });

        mainViewModel.mutableFt8MessageList.observe(getViewLifecycleOwner(), msgs -> rebuildExchange());
    }

    @SuppressLint("NotifyDataSetChanged")
    private void rebuildExchange() {
        exchangeMessages.clear();

        if (focusedCallsign.isEmpty()) {
            updateVisibility(false);
            return;
        }

        // Collect RX messages involving focusedCallsign
        for (Ft8Message msg : mainViewModel.ft8Messages) {
            if (focusedCallsign.equals(msg.getCallsignFrom())
                    || focusedCallsign.equals(msg.getCallsignTo())) {
                exchangeMessages.add(msg);
            }
        }

        // Collect TX messages from transmit queue involving focusedCallsign
        for (Ft8Message msg : GeneralVariables.transmitMessages) {
            if (focusedCallsign.equals(msg.getCallsignFrom())
                    || focusedCallsign.equals(msg.getCallsignTo())) {
                if (!exchangeMessages.contains(msg)) {
                    exchangeMessages.add(msg);
                }
            }
        }

        // Sort by time
        exchangeMessages.sort(Comparator.comparingLong(m -> m.utcTime));

        updateVisibility(!exchangeMessages.isEmpty() || !focusedCallsign.isEmpty());
        qsoAdapter.notifyDataSetChanged();
        if (!exchangeMessages.isEmpty()) {
            qsoRecyclerView.scrollToPosition(exchangeMessages.size() - 1);
        }
    }

    private void updateVisibility(boolean hasCallsign) {
        if (focusedCallsign.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            qsoRecyclerView.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            qsoRecyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void updateHeader() {
        if (focusedCallsign.isEmpty()) {
            callsignHeaderView.setText(R.string.nav_menu_title_qso);
        } else {
            callsignHeaderView.setText(
                    String.format(getString(R.string.qso_with), focusedCallsign));
        }
    }

    private void setupActionButtons(View root) {
        Button step1 = root.findViewById(R.id.qsoStep1Button);
        Button step2 = root.findViewById(R.id.qsoStep2Button);
        Button step3 = root.findViewById(R.id.qsoStep3Button);
        Button step4 = root.findViewById(R.id.qsoStep4Button);
        Button step5 = root.findViewById(R.id.qsoStep5Button);

        step1.setOnClickListener(v -> transmitStep(1));
        step2.setOnClickListener(v -> transmitStep(2));
        step3.setOnClickListener(v -> transmitStep(3));
        step4.setOnClickListener(v -> transmitStep(4));
        step5.setOnClickListener(v -> transmitStep(5));
    }

    private void transmitStep(int step) {
        if (focusedCallsign.isEmpty()) return;

        // Find the most recent message from this callsign to use as context
        Ft8Message ctx = null;
        for (int i = mainViewModel.ft8Messages.size() - 1; i >= 0; i--) {
            Ft8Message msg = mainViewModel.ft8Messages.get(i);
            if (focusedCallsign.equals(msg.getCallsignFrom())) {
                ctx = msg;
                break;
            }
        }
        if (ctx == null) return;

        mainViewModel.addFollowCallsign(focusedCallsign);
        if (!mainViewModel.ft8TransmitSignal.isActivated()) {
            mainViewModel.ft8TransmitSignal.setActivated(true);
            GeneralVariables.transmitMessages.add(ctx);
        }
        mainViewModel.ft8TransmitSignal.setTransmit(
                ctx.getFromCallTransmitCallsign(), step, ctx.extraInfo);
        mainViewModel.ft8TransmitSignal.transmitNow();
        GeneralVariables.resetLaunchSupervision();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
}
