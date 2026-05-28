package com.example.tramquantrac.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.tramquantrac.R;
import com.example.tramquantrac.models.CurrentData;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private Spinner spinnerStations;
    private TextView tvTemp, tvHumi, tvDust, tvMQ135, tvUpdateTime;
    private TextView tvMarqueeStatus, tvAiPrediction;
    private PieChart pieChartAQI;
    private BarChart barChartStats;

    private DatabaseReference rootStationsRef;
    private ValueEventListener currentDataListener;
    private ValueEventListener historyDataListener;

    private List<String> stationKeysList = new ArrayList<>();
    private List<String> stationNamesList = new ArrayList<>();
    private ArrayAdapter<String> spinnerAdapter;

    public HomeFragment() {
        // Constructor rỗng
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // 1. Ánh xạ View từ XML mới
        spinnerStations = view.findViewById(R.id.spinnerStations);
        tvUpdateTime = view.findViewById(R.id.tvUpdateTime);
        tvTemp = view.findViewById(R.id.tvTemp);
        tvHumi = view.findViewById(R.id.tvHumi);
        tvDust = view.findViewById(R.id.tvDust);
        tvMQ135 = view.findViewById(R.id.tvMQ135);

        tvMarqueeStatus = view.findViewById(R.id.tvMarqueeStatus);
        tvAiPrediction = view.findViewById(R.id.tvAiPrediction);
        pieChartAQI = view.findViewById(R.id.pieChartAQI);
        barChartStats = view.findViewById(R.id.barChartStats);

        // KÍCH HOẠT HIỆU ỨNG DÒNG CHỮ CHẠY (Bắt buộc)
        tvMarqueeStatus.setSelected(true);

        setupCharts();

        // 2. Cấu hình Spinner
        spinnerAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, stationNamesList);
        spinnerStations.setAdapter(spinnerAdapter);

        // 3. Tải danh sách Trạm động từ Firebase
        rootStationsRef = FirebaseDatabase.getInstance().getReference("stations");
        loadStationsMenu();

        // 4. Bắt sự kiện chọn Trạm -> Lưu vào SharedPreferences & Kéo dữ liệu
        spinnerStations.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedStationKey = stationKeysList.get(position);

                requireActivity().getSharedPreferences("AppConfig", android.content.Context.MODE_PRIVATE)
                        .edit()
                        .putString("SELECTED_STATION", selectedStationKey)
                        .apply();

                listenToStationData(selectedStationKey);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        return view;
    }

    private void loadStationsMenu() {
        rootStationsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                stationKeysList.clear();
                stationNamesList.clear();

                for (DataSnapshot stationSnap : snapshot.getChildren()) {
                    String key = stationSnap.getKey();
                    String name = stationSnap.child("name").getValue(String.class);

                    if (name != null) {
                        stationKeysList.add(key);
                        stationNamesList.add(name);
                    }
                }
                spinnerAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(), "Lỗi tải danh sách trạm!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void listenToStationData(String stationKey) {
        DatabaseReference selectedStationRef = rootStationsRef.child(stationKey);

        if (currentDataListener != null) selectedStationRef.child("current").removeEventListener(currentDataListener);
        if (historyDataListener != null) selectedStationRef.child("history").removeEventListener(historyDataListener);

        // --- A. LẮNG NGHE DỮ LIỆU HIỆN TẠI (Thẻ & PieChart & AI Text) ---
        currentDataListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                CurrentData data = snapshot.getValue(CurrentData.class);
                if (data != null) {
                    tvTemp.setText(data.temp + " °C");
                    tvHumi.setText(data.humi + " %");
                    tvDust.setText(data.dust + " µg/m³");
                    tvMQ135.setText(data.mq135 + " PPM");
                    if(data.time != null) tvUpdateTime.setText("Cập nhật lúc: " + data.time);

                    // Cập nhật biểu đồ tròn và lời khuyên AI
                    updatePieChartAQI(data.dust, data.mq135);
                    updateDynamicTexts(data.temp, data.dust);

                } else {
                    tvTemp.setText("-- °C"); tvHumi.setText("-- %");
                    tvDust.setText("--"); tvMQ135.setText("--");
                    pieChartAQI.clear();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        selectedStationRef.child("current").addValueEventListener(currentDataListener);

        // --- B. LẮNG NGHE LỊCH SỬ (Vẽ biểu đồ Cột Biến Động) ---
        historyDataListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<BarEntry> dustEntries = new ArrayList<>();
                int index = 0;
                // Giới hạn 7 mốc gần nhất để vẽ biểu đồ cột
                for (DataSnapshot data : snapshot.getChildren()) {
                    Double dust = data.child("dust").getValue(Double.class);
                    if (dust != null) {
                        dustEntries.add(new BarEntry(index++, dust.floatValue()));
                    }
                }
                updateBarChart(dustEntries);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        selectedStationRef.child("history").limitToLast(7).addValueEventListener(historyDataListener);
    }

    // =================================================================
    // CÁC HÀM CẤU HÌNH VÀ VẼ BIỂU ĐỒ (MPAndroidChart)
    // =================================================================

    private void setupCharts() {
        // Cấu hình Biểu đồ tròn
        pieChartAQI.setTouchEnabled(false);
        pieChartAQI.getDescription().setEnabled(false);
        pieChartAQI.setDrawHoleEnabled(true);
        pieChartAQI.setHoleColor(Color.TRANSPARENT);
        pieChartAQI.setCenterText("AQI");
        pieChartAQI.setCenterTextSize(18f);
        pieChartAQI.getLegend().setEnabled(true);

        // Cấu hình Biểu đồ cột
        barChartStats.setTouchEnabled(false);
        barChartStats.getDescription().setEnabled(false);
        barChartStats.getLegend().setEnabled(false);
        XAxis xAxis = barChartStats.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        barChartStats.getAxisRight().setEnabled(false);
    }

    private void updatePieChartAQI(double dust, double gas) {
        ArrayList<PieEntry> entries = new ArrayList<>();
        entries.add(new PieEntry((float) dust, "Bụi PM2.5"));
        entries.add(new PieEntry((float) gas, "Khí Gas"));

        PieDataSet dataSet = new PieDataSet(entries, "");

        // Cài đặt màu sắc: Tím (Bụi) và Xanh Ngọc (Gas)
        ArrayList<Integer> colors = new ArrayList<>();
        colors.add(Color.parseColor("#8B5CF6"));
        colors.add(Color.parseColor("#10B981"));
        dataSet.setColors(colors);

        PieData pieData = new PieData(dataSet);
        pieData.setValueTextSize(14f);
        pieData.setValueTextColor(Color.WHITE);

        pieChartAQI.setData(pieData);
        pieChartAQI.invalidate(); // Cập nhật lại đồ thị
    }

    private void updateBarChart(List<BarEntry> entries) {
        if (entries.isEmpty()) {
            barChartStats.clear();
            return;
        }
        BarDataSet dataSet = new BarDataSet(entries, "Biến động Bụi");
        dataSet.setColor(Color.parseColor("#3B82F6")); // Màu xanh dương
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barChartStats.setData(barData);
        barChartStats.animateY(1000); // Hiệu ứng mọc cột từ dưới lên
    }

    // =================================================================
    // HÀM XỬ LÝ TEXT THÔNG MINH (DỰ ĐOÁN & CẢNH BÁO)
    // =================================================================
    private void updateDynamicTexts(double temp, double dust) {
        // Lời khuyên AI
        if (dust > 100) {
            tvAiPrediction.setText("Phân tích AI: Chất lượng không khí đang RẤT XẤU. Tuyệt đối không tập thể dục ngoài trời lúc này. Hãy bật máy lọc không khí trong nhà!");
            tvAiPrediction.setTextColor(Color.parseColor("#EF4444")); // Đỏ
        } else if (temp > 35) {
            tvAiPrediction.setText("Phân tích AI: Nhiệt độ ngoài trời đang đạt ngưỡng cực cao. Có nguy cơ sốc nhiệt nếu hoạt động dưới nắng. Hãy uống nhiều nước!");
            tvAiPrediction.setTextColor(Color.parseColor("#F97316")); // Cam
        } else {
            tvAiPrediction.setText("Phân tích AI: Dữ liệu đang ở mức ổn định. Thời tiết khá thuận lợi để bạn có thể ra ngoài hoặc mở cửa sổ đón gió.");
            tvAiPrediction.setTextColor(Color.parseColor("#16A34A")); // Xanh
        }

        // Chữ chạy Marquee khẩn cấp
        String marqueeText = String.format("📡 BẢN TIN TRẠM: Nhiệt độ hiện tại %s°C - Bụi mịn PM2.5 ở mức %s µg/m³. ", temp, dust);
        if (dust > 80) marqueeText += " ⚠️ KHUYẾN CÁO: Sử dụng khẩu trang khi ra đường!";
        tvMarqueeStatus.setText(marqueeText);
    }
}