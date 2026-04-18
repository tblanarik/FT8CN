package com.bg7yoz.ft8cn.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import com.bg7yoz.ft8cn.Ft8Message;
import com.bg7yoz.ft8cn.GeneralVariables;
import com.bg7yoz.ft8cn.R;
import com.bg7yoz.ft8cn.timer.UtcTimer;

import java.util.ArrayList;

public class DecodeAdapter extends RecyclerView.Adapter<DecodeAdapter.DecodeItemHolder> {

    public interface OnItemTapListener {
        void onTap(Ft8Message message);
    }

    private final Context context;
    private final ArrayList<Ft8Message> messages;
    private OnItemTapListener tapListener;

    public DecodeAdapter(Context context, ArrayList<Ft8Message> messages) {
        this.context = context;
        this.messages = messages;
    }

    public void setOnItemTapListener(OnItemTapListener listener) {
        this.tapListener = listener;
    }

    public Ft8Message getItem(int position) {
        if (position < 0 || position >= messages.size()) return null;
        return messages.get(position);
    }

    @NonNull
    @Override
    public DecodeItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.decode_message_item, parent, false);
        return new DecodeItemHolder(view);
    }

    @SuppressLint("ResourceAsColor")
    @Override
    public void onBindViewHolder(@NonNull DecodeItemHolder holder, int position) {
        Ft8Message msg = messages.get(position);
        holder.root.setTag(position);

        // Time as HH:MM
        String hhmmss = UtcTimer.getTimeHHMMSS(msg.utcTime);
        if (hhmmss.length() >= 4) {
            holder.timeView.setText(hhmmss.substring(0, 2) + ":" + hhmmss.substring(2, 4));
        } else {
            holder.timeView.setText(hhmmss);
        }

        holder.snrView.setText(msg.getdB());
        holder.freqView.setText(msg.getFreq_hz());
        holder.messageView.setText(msg.getMessageText(true));

        // Strikethrough if already worked on this band
        if (GeneralVariables.checkQSLCallsign(msg.getCallsignFrom())) {
            holder.messageView.setPaintFlags(
                    holder.messageView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            holder.messageView.setPaintFlags(
                    holder.messageView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
        }

        // Background & text color by message type
        if (msg.inMyCall()) {
            holder.root.setBackgroundResource(R.drawable.calling_list_cell_1_style);
            holder.messageView.setTextColor(context.getColor(R.color.message_in_my_call_text_color));
        } else if (msg.checkIsCQ()) {
            holder.root.setBackgroundColor(context.getColor(R.color.textview_cq_color));
            holder.messageView.setTextColor(context.getColor(R.color.message_text_color));
        } else if (GeneralVariables.checkQSLCallsign_OtherBand(msg.getCallsignFrom())) {
            holder.root.setBackgroundResource(R.drawable.calling_list_cell_style);
            holder.messageView.setTextColor(context.getColor(R.color.fromcall_is_qso_text_color));
        } else {
            holder.root.setBackgroundResource(R.drawable.calling_list_cell_style);
            holder.messageView.setTextColor(context.getColor(R.color.message_text_color));
        }

        holder.root.setOnClickListener(v -> {
            if (tapListener != null) tapListener.onTap(msg);
        });
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class DecodeItemHolder extends RecyclerView.ViewHolder {
        ConstraintLayout root;
        TextView timeView;
        TextView snrView;
        TextView freqView;
        TextView messageView;

        DecodeItemHolder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.decodeItemRoot);
            timeView = itemView.findViewById(R.id.decodeTimeTextView);
            snrView = itemView.findViewById(R.id.decodeSnrTextView);
            freqView = itemView.findViewById(R.id.decodeFreqTextView);
            messageView = itemView.findViewById(R.id.decodeMessageTextView);
        }
    }
}
