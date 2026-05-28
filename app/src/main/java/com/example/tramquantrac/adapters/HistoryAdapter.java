package com.example.tramquantrac.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tramquantrac.R;
import com.example.tramquantrac.models.CurrentData;

import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    private List<CurrentData> historyList;

    public HistoryAdapter(List<CurrentData> historyList) {
        this.historyList = historyList;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        CurrentData data = historyList.get(position);

        holder.tvTime.setText(data.time);
        holder.tvTempHum.setText(String.format("Nhiệt: %s°C | Ẩm: %s%%", data.temp, data.humi));
        holder.tvDustGas.setText(String.format("Bụi mịn: %s | Khí: %s", data.dust, data.mq135));
    }

    @Override
    public int getItemCount() {
        return historyList != null ? historyList.size() : 0;
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvTempHum, tvDustGas;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvTempHum = itemView.findViewById(R.id.tvTempHum);
            tvDustGas = itemView.findViewById(R.id.tvDustGas);
        }
    }
}