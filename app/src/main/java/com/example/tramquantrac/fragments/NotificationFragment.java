package com.example.tramquantrac.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.tramquantrac.R;
import com.google.android.material.tabs.TabLayout;
import java.util.ArrayList;
import java.util.List;

public class NotificationFragment extends Fragment {

    private TabLayout tabLayout;
    private SearchView searchView;
    private RecyclerView rvNotifications;
    private NotifAdapter adapter;
    private List<Notification> allNotifs = new ArrayList<>();
    private List<Notification> currentList = new ArrayList<>();
    private String currentCategory = "Tất cả";

    public NotificationFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notification, container, false);

        tabLayout = view.findViewById(R.id.tabLayout);
        searchView = view.findViewById(R.id.searchView);
        rvNotifications = view.findViewById(R.id.rvNotifications);

        // Khởi tạo các Tab danh mục
        String[] categories = {"Tất cả", "Vượt ngưỡng", "App", "Thiết bị", "Bảo trì"};
        for (String cat : categories) {
            tabLayout.addTab(tabLayout.newTab().setText(cat));
        }

        // Tạo dữ liệu ảo mẫu để kiểm tra tính năng Lọc & Tìm kiếm
        allNotifs.add(new Notification("Cảnh báo Bụi PM2.5", "Mức bụi vượt quá 50 µg/m³. Khuyên dùng khẩu trang!", "Vượt ngưỡng", "10 phút trước"));
        allNotifs.add(new Notification("Cập nhật phiên bản", "Ứng dụng vừa được nâng cấp tính năng AI.", "App", "1 giờ trước"));
        allNotifs.add(new Notification("Kiểm tra cảm biến", "Cảm biến MQ135 có dấu hiệu chập chờn điện áp.", "Thiết bị", "Hôm qua"));
        allNotifs.add(new Notification("Lịch bảo trì trạm", "Trạm 1 sẽ ngừng gửi dữ liệu từ 2h-3h sáng mai.", "Bảo trì", "Hôm qua"));
        allNotifs.add(new Notification("Nhiệt độ tăng cao", "Nhiệt độ ngoài trời đạt 38°C. Cẩn thận sốc nhiệt.", "Vượt ngưỡng", "2 ngày trước"));

        // Thiết lập Adapter
        rvNotifications.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new NotifAdapter(currentList);
        rvNotifications.setAdapter(adapter);
        filterData("", "Tất cả");

        // Bắt sự kiện chuyển Tab
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentCategory = tab.getText().toString();
                filterData(searchView.getQuery().toString(), currentCategory);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Bắt sự kiện gõ phím tìm kiếm
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) { return false; }
            @Override
            public boolean onQueryTextChange(String newText) {
                filterData(newText, currentCategory);
                return true;
            }
        });

        return view;
    }

    // Hàm Lọc dữ liệu theo Từ khóa + Danh mục
    private void filterData(String query, String category) {
        currentList.clear();
        for (Notification n : allNotifs) {
            boolean matchesCat = category.equals("Tất cả") || n.type.equals(category);
            boolean matchesSearch = n.title.toLowerCase().contains(query.toLowerCase())
                    || n.content.toLowerCase().contains(query.toLowerCase());
            if (matchesCat && matchesSearch) {
                currentList.add(n);
            }
        }
        adapter.notifyDataSetChanged();
    }

    // --- MÔ HÌNH DỮ LIỆU & ADAPTER (Viết gộp cho gọn) ---
    class Notification {
        String title, content, type, time;
        public Notification(String title, String content, String type, String time) {
            this.title = title; this.content = content; this.type = type; this.time = time;
        }
    }

    class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.VH> {
        List<Notification> list;
        public NotifAdapter(List<Notification> list) { this.list = list; }
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false));
        }
        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Notification n = list.get(position);
            holder.title.setText(n.title);
            holder.content.setText(n.content);
            holder.time.setText(n.time);
            // Đổi màu tiêu đề nếu là cảnh báo vượt ngưỡng
            if (n.type.equals("Vượt ngưỡng")) holder.title.setTextColor(android.graphics.Color.RED);
            else holder.title.setTextColor(android.graphics.Color.parseColor("#0F172A"));
        }
        @Override public int getItemCount() { return list.size(); }
        class VH extends RecyclerView.ViewHolder {
            TextView title, content, time;
            public VH(@NonNull View v) {
                super(v);
                title = v.findViewById(R.id.tvNotifTitle);
                content = v.findViewById(R.id.tvNotifContent);
                time = v.findViewById(R.id.tvNotifTime);
            }
        }
    }
}