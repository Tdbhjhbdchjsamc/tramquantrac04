package com.example.tramquantrac.fragments;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.tramquantrac.R;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ChartFragment extends Fragment {

    private LineChart chartTempHumi, chartGas;
    private BarChart chartDust;
    private LinearLayout btnStartDate, btnEndDate;
    private TextView tvCurrentStation, tvStartDate, tvEndDate, tvSafetyLevel, tvSafetyDetails;
    private TextView btnAnalyzeTemp, btnAnalyzeDust, btnAnalyzeGas;

    private DatabaseReference historyRef;
    private long startTimestamp, endTimestamp;

    // Biến lưu trữ cực trị cho BottomSheet
    private float maxTemp = 0, minTemp = 999, avgTemp = 0;
    private float maxHumi = 0, minHumi = 999, avgHumi = 0;
    private float maxDust = 0, minDust = 999, avgDust = 0;
    private float maxGas = 0, minGas = 999, avgGas = 0;

    public ChartFragment() {}

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chart, container, false);

        // 1. Ánh xạ View
        chartTempHumi = view.findViewById(R.id.chartTempHumi);
        chartDust = view.findViewById(R.id.chartDust);
        chartGas = view.findViewById(R.id.chartGas);
        btnStartDate = view.findViewById(R.id.btnStartDate);
        btnEndDate = view.findViewById(R.id.btnEndDate);
        tvStartDate = view.findViewById(R.id.tvStartDate);
        tvEndDate = view.findViewById(R.id.tvEndDate);
        tvCurrentStation = view.findViewById(R.id.tvCurrentStation);
        tvSafetyLevel = view.findViewById(R.id.tvSafetyLevel);
        tvSafetyDetails = view.findViewById(R.id.tvSafetyDetails);

        btnAnalyzeTemp = view.findViewById(R.id.btnAnalyzeTemp);
        btnAnalyzeDust = view.findViewById(R.id.btnAnalyzeDust);
        btnAnalyzeGas = view.findViewById(R.id.btnAnalyzeGas);

        setupChartAppearance(chartTempHumi);
        setupChartAppearance(chartGas);
        setupBarChartAppearance(chartDust);

        // 2. Khởi tạo mốc thời gian (7 ngày qua)
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59);
        endTimestamp = cal.getTimeInMillis();
        cal.add(Calendar.DAY_OF_YEAR, -7);
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0);
        startTimestamp = cal.getTimeInMillis();
        updateDateTexts();

        SharedPreferences prefs = requireActivity().getSharedPreferences("AppConfig", Context.MODE_PRIVATE);
        String currentStation = prefs.getString("SELECTED_STATION", "station1");
        tvCurrentStation.setText("Nguồn dữ liệu: " + currentStation.toUpperCase());
        historyRef = FirebaseDatabase.getInstance().getReference("stations/" + currentStation + "/history");

        // 3. Sự kiện Click
        btnStartDate.setOnClickListener(v -> openDatePicker(true));
        btnEndDate.setOnClickListener(v -> openDatePicker(false));

        btnAnalyzeTemp.setOnClickListener(v -> showDeepAnalysisSheet("TEMP_HUMI"));
        btnAnalyzeDust.setOnClickListener(v -> showDeepAnalysisSheet("DUST"));
        btnAnalyzeGas.setOnClickListener(v -> showDeepAnalysisSheet("GAS"));

        loadAndProcessData();
        return view;
    }

    private void openDatePicker(boolean isStart) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(isStart ? startTimestamp : endTimestamp);

        DatePickerDialog dialog = new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            Calendar newDate = Calendar.getInstance();
            if (isStart) {
                newDate.set(year, month, dayOfMonth, 0, 0, 0);
                if (newDate.getTimeInMillis() > endTimestamp) {
                    Toast.makeText(getContext(), "Lỗi: Ngày bắt đầu không thể sau Ngày kết thúc!", Toast.LENGTH_SHORT).show();
                    return;
                }
                startTimestamp = newDate.getTimeInMillis();
            } else {
                newDate.set(year, month, dayOfMonth, 23, 59, 59);
                if (newDate.getTimeInMillis() < startTimestamp) {
                    Toast.makeText(getContext(), "Lỗi: Ngày kết thúc không thể trước Ngày bắt đầu!", Toast.LENGTH_SHORT).show();
                    return;
                }
                endTimestamp = newDate.getTimeInMillis();
            }
            updateDateTexts();
            loadAndProcessData();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void updateDateTexts() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM", new Locale("vi", "VN"));
        tvStartDate.setText("Từ: " + sdf.format(startTimestamp));
        tvEndDate.setText("Đến: " + sdf.format(endTimestamp));
    }

    private void loadAndProcessData() {
        historyRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Entry> tempEntries = new ArrayList<>(); List<Entry> humiEntries = new ArrayList<>();
                List<BarEntry> dustEntries = new ArrayList<>(); List<Entry> gasEntries = new ArrayList<>();

                // Reset cực trị
                maxTemp = 0; minTemp = 999; maxHumi = 0; minHumi = 999;
                maxDust = 0; minDust = 999; maxGas = 0; minGas = 999;
                double sumT = 0, sumH = 0, sumD = 0, sumG = 0;
                int count = 0;

                for (DataSnapshot data : snapshot.getChildren()) {
                    try {
                        long timestamp = Long.parseLong(data.getKey());
                        if (timestamp >= startTimestamp && timestamp <= endTimestamp) {
                            float temp = data.child("temp").getValue(Float.class);
                            float humi = data.child("humi").getValue(Float.class);
                            float dust = data.child("dust").getValue(Float.class);
                            float gas = data.child("mq135").getValue(Float.class);

                            // Tính cực trị
                            if(temp > maxTemp) maxTemp = temp; if(temp < minTemp) minTemp = temp;
                            if(humi > maxHumi) maxHumi = humi; if(humi < minHumi) minHumi = humi;
                            if(dust > maxDust) maxDust = dust; if(dust < minDust) minDust = dust;
                            if(gas > maxGas) maxGas = gas; if(gas < minGas) minGas = gas;

                            tempEntries.add(new Entry(count, temp)); humiEntries.add(new Entry(count, humi));
                            dustEntries.add(new BarEntry(count, dust)); gasEntries.add(new Entry(count, gas));

                            sumT += temp; sumH += humi; sumD += dust; sumG += gas;
                            count++;
                        }
                    } catch (Exception ignored) {}
                }

                if (count > 0) {
                    avgTemp = (float) (sumT / count); avgHumi = (float) (sumH / count);
                    avgDust = (float) (sumD / count); avgGas = (float) (sumG / count);

                    drawTempHumiChart(tempEntries, humiEntries); drawDustChart(dustEntries); drawGasChart(gasEntries);
                    calculateSafetyIndex(avgTemp, avgDust, avgGas);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void calculateSafetyIndex(double aTemp, double aDust, double aGas) {
        tvSafetyDetails.setText(String.format(Locale.US, "TB Nhiệt độ: %.1f°C | Bụi: %.1f | Gas: %.1f", aTemp, aDust, aGas));
        if (aDust > 100 || aGas > 200 || aTemp > 38) {
            tvSafetyLevel.setText("MỨC ĐỘ NGUY HẠI 🔴"); tvSafetyLevel.setTextColor(Color.parseColor("#EF4444"));
        } else if (aDust > 60 || aGas > 150 || aTemp > 35) {
            tvSafetyLevel.setText("CẦN CHÚ Ý CẢNH BÁO 🟠"); tvSafetyLevel.setTextColor(Color.parseColor("#F59E0B"));
        } else {
            tvSafetyLevel.setText("TRONG LÀNH, AN TOÀN 🟢"); tvSafetyLevel.setTextColor(Color.parseColor("#10B981"));
        }
    }

    // --- HIỂN THỊ BOTTOM SHEET PHÂN TÍCH ---
    private void showDeepAnalysisSheet(String type) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheetView = getLayoutInflater().inflate(R.layout.layout_bottom_sheet_analysis, null);
        dialog.setContentView(sheetView);

        TextView tvTitle = sheetView.findViewById(R.id.tvSheetTitle);
        TextView tvMax = sheetView.findViewById(R.id.tvMaxVal);
        TextView tvMin = sheetView.findViewById(R.id.tvMinVal);
        TextView tvAvg = sheetView.findViewById(R.id.tvAvgVal);
        TextView tvAdvice = sheetView.findViewById(R.id.tvExpertAdvice);

        if (type.equals("TEMP_HUMI")) {
            tvTitle.setText("PHÂN TÍCH NHIỆT ĐỘ & ĐỘ ẨM");
            tvMax.setText(String.format(Locale.US, "%.1f°C\n%.1f%%", maxTemp, maxHumi));
            tvMin.setText(String.format(Locale.US, "%.1f°C\n%.1f%%", minTemp, minHumi));
            tvAvg.setText(String.format(Locale.US, "%.1f°C\n%.1f%%", avgTemp, avgHumi));

            if(avgTemp > 35) tvAdvice.setText("Khí hậu đang trong giai đoạn cực đoan. Nhiệt độ trung bình vượt ngưỡng 35°C kết hợp độ ẩm khiến cảm nhận thực tế oi bức hơn nhiều. Khuyến nghị bật điều hòa không khí và hạn chế ra ngoài.");
            else tvAdvice.setText("Tương quan Nhiệt - Ẩm đang ở mức ổn định. Khí hậu lý tưởng cho các hoạt động sinh hoạt.");
        }
        else if (type.equals("DUST")) {
            tvTitle.setText("PHÂN TÍCH BỤI MỊN PM2.5");
            tvMax.setText(String.format(Locale.US, "%.1f", maxDust));
            tvMin.setText(String.format(Locale.US, "%.1f", minDust));
            tvAvg.setText(String.format(Locale.US, "%.1f", avgDust));

            if(avgDust > 80) tvAdvice.setText("CẢNH BÁO: Hạt PM2.5 có kích thước siêu vi, dễ dàng xâm nhập sâu vào túi phổi và hệ tuần hoàn. Chỉ số cực đại lên tới " + maxDust + " là mức rất nguy hiểm. Cần đeo khẩu trang N95 khi di chuyển.");
            else tvAdvice.setText("Nồng độ bụi mịn PM2.5 đang được kiểm soát tốt, không gây áp lực lên hệ hô hấp.");
        }
        else if (type.equals("GAS")) {
            tvTitle.setText("PHÂN TÍCH KHÍ GAS (MQ135)");
            tvMax.setText(String.format(Locale.US, "%.1f", maxGas));
            tvMin.setText(String.format(Locale.US, "%.1f", minGas));
            tvAvg.setText(String.format(Locale.US, "%.1f", avgGas));

            if(avgGas > 150) tvAdvice.setText("Cảm biến MQ135 phát hiện hỗn hợp khí độc (NH3, NOx, Alcohol, Benzene...) tăng cao. Sự rò rỉ khí gas hoặc khí thải công nghiệp đang hiện diện. Cần thiết lập hệ thống thông gió lập tức!");
            else tvAdvice.setText("Không gian an toàn, không phát hiện rò rỉ khí độc hại hay mật độ CO2 quá tải.");
        }

        dialog.show();
    }

    private void setupChartAppearance(LineChart chart) { chart.getDescription().setEnabled(false); chart.setDrawGridBackground(false); chart.getAxisRight().setEnabled(false); chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM); chart.getXAxis().setDrawGridLines(false); }
    private void setupBarChartAppearance(BarChart chart) { chart.getDescription().setEnabled(false); chart.setDrawGridBackground(false); chart.getAxisRight().setEnabled(false); chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM); }

    private void drawTempHumiChart(List<Entry> temp, List<Entry> humi) {
        LineDataSet tempSet = new LineDataSet(temp, "Nhiệt độ (°C)"); tempSet.setColor(Color.parseColor("#EF4444")); tempSet.setLineWidth(2f); tempSet.setDrawCircles(false); tempSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        LineDataSet humiSet = new LineDataSet(humi, "Độ ẩm (%)"); humiSet.setColor(Color.parseColor("#3B82F6")); humiSet.setLineWidth(2f); humiSet.setDrawCircles(false); humiSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        LineData data = new LineData(tempSet, humiSet); data.setDrawValues(false); chartTempHumi.setData(data); chartTempHumi.animateX(1000);
    }
    private void drawDustChart(List<BarEntry> dust) {
        BarDataSet dustSet = new BarDataSet(dust, "Bụi PM2.5"); dustSet.setColor(Color.parseColor("#8B5CF6"));
        BarData data = new BarData(dustSet); data.setDrawValues(false); chartDust.setData(data); chartDust.animateY(1000);
    }
    private void drawGasChart(List<Entry> gas) {
        LineDataSet gasSet = new LineDataSet(gas, "Khí Gas MQ135"); gasSet.setColor(Color.parseColor("#F59E0B")); gasSet.setLineWidth(2f); gasSet.setDrawCircles(false); gasSet.setMode(LineDataSet.Mode.CUBIC_BEZIER); gasSet.setDrawFilled(true); gasSet.setFillColor(Color.parseColor("#FDE68A"));
        LineData data = new LineData(gasSet); data.setDrawValues(false); chartGas.setData(data); chartGas.animateXY(800, 800);
    }
}