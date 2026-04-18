package com.bg7yoz.ft8cn.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bg7yoz.ft8cn.Ft8Message;
import com.bg7yoz.ft8cn.R;
import com.bg7yoz.ft8cn.timer.UtcTimer;

import java.util.ArrayList;

public class QsoAdapter extends RecyclerView.Adapter<QsoAdapter.QsoItemHolder> {

    private final Context context;
    private final ArrayList<Ft8Message> messages;

    public QsoAdapter(Context context, ArrayList<Ft8Message> messages) {
        this.context = context;
        this.messages = messages;
    }

    @NonNull
    @Override
    public QsoItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.qso_message_item, parent, false);
        return new QsoItemHolder(view);
    }

    @SuppressLint({"DefaultLocale", "SetTextI18n"})
    @Override
    public void onBindViewHolder(@NonNull QsoItemHolder holder, int position) {
        Ft8Message msg = messages.get(position);
        boolean isTx = msg.freq_hz <= 0.01f;

        holder.messageView.setText(msg.getMessageText(false));

        // Meta line: time (+ snr/freq for RX)
        String hhmmss = UtcTimer.getTimeHHMMSS(msg.utcTime);
        String time = (hhmmss.length() >= 4)
                ? hhmmss.substring(0, 2) + ":" + hhmmss.substring(2, 4)
                : hhmmss;

        if (isTx) {
            holder.metaView.setText(time + "  TX");
        } else {
            holder.metaView.setText(time + "  " + msg.getdB() + " dB  " + msg.getFreq_hz() + " Hz");
        }

        // Align bubble: TX = right, RX = left
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) holder.bubble.getLayoutParams();
        if (isTx) {
            params.gravity = Gravity.END;
            holder.bubble.setBackgroundResource(R.drawable.calling_list_cell_1_style);
        } else {
            params.gravity = Gravity.START;
            holder.bubble.setBackgroundResource(R.drawable.calling_list_cell_2_style);
        }
        holder.bubble.setLayoutParams(params);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class QsoItemHolder extends RecyclerView.ViewHolder {
        LinearLayout bubble;
        TextView messageView;
        TextView metaView;

        QsoItemHolder(@NonNull View itemView) {
            super(itemView);
            bubble = itemView.findViewById(R.id.qsoBubble);
            messageView = itemView.findViewById(R.id.qsoMessageTextView);
            metaView = itemView.findViewById(R.id.qsoMetaTextView);
        }
    }
}
