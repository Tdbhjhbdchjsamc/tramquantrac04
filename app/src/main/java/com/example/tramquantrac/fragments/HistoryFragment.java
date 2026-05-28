package com.example.tramquantrac.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tramquantrac.R;
import com.example.tramquantrac.adapters.HistoryAdapter;
import com.example.tramquantrac.models.CurrentData;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HistoryFragment extends Fragment {

    private RecyclerView recyclerView;
    private HistoryAdapter adapter;
    private List<CurrentData> historyList;
    private DatabaseReference historyRef;

    public HistoryFragment() {
        // Constructor rỗng
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        recyclerView = view.findViewById(R.id.recyclerViewHistory);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        historyList = new ArrayList<>();
        adapter = new HistoryAdapter(historyList);
        recyclerView.setAdapter(adapter);

        // 1. ĐỌC TRẠM ĐANG ĐƯỢC CHỌN TỪ BỘ NHỚ
        android.content.SharedPreferences prefs = requireActivity().getSharedPreferences("AppConfig", android.content.Context.MODE_PRIVATE);
        String currentStation = prefs.getString("SELECTED_STATION", "station1");

        // 2. TRỎ FIREBASE VÀO ĐÚNG TRẠM ĐÓ ĐỂ LẤY LỊCH SỬ
        historyRef = FirebaseDatabase.getInstance().getReference("stations/" + currentStation + "/history");
        loadHistoryData();

        return view;
    }

    private void loadHistoryData() {
        historyRef.limitToLast(50).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                historyList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    CurrentData record = data.getValue(CurrentData.class);
                    if (record != null) {
                        historyList.add(record);
                    }
                }

                // Đảo ngược danh sách để hiển thị dữ liệu mới đo đạc lên đầu
                Collections.reverse(historyList);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Lỗi tải lịch sử: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}