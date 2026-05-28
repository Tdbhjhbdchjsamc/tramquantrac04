package com.example.tramquantrac.activities;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tramquantrac.R;
import com.example.tramquantrac.models.CurrentData;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatAiActivity extends AppCompatActivity {

    // Khóa API của bạn
    private static final String GEMINI_API_KEY = "AIzaSyALGc0HbKp5jbaeWEluMXmX57yoJEnvd9M";

    private RecyclerView rvChat;
    private EditText edtMessage;
    private ImageButton btnSend, btnBack;
    private ChatAdapter adapter;
    private List<Message> messageList = new ArrayList<>();

    // Biến lưu trữ số liệu thực tế từ trạm
    private DatabaseReference currentRef;
    private String currentEnvironmentStatus = "Chưa có dữ liệu cảm biến mới.";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_ai);

        rvChat = findViewById(R.id.rvChat);
        edtMessage = findViewById(R.id.edtMessage);
        btnSend = findViewById(R.id.btnSend);
        btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        adapter = new ChatAdapter(messageList);
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(adapter);

        // 1. ĐỌC TRẠM BẠN ĐANG CHỌN Ở MÀN HÌNH CHÍNH
        android.content.SharedPreferences prefs = getSharedPreferences("AppConfig", android.content.Context.MODE_PRIVATE);
        String currentStation = prefs.getString("SELECTED_STATION", "station1");

        // 2. KẾT NỐI VÀ LẤY DỮ LIỆU ĐÚNG TRẠM ĐÓ CHO AI PHÂN TÍCH
        currentRef = FirebaseDatabase.getInstance().getReference("stations/" + currentStation + "/current");
        currentRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                CurrentData data = snapshot.getValue(CurrentData.class);
                if (data != null) {
                    currentEnvironmentStatus = String.format(
                            "Nhiệt độ: %s°C, Độ ẩm: %s%%, Bụi PM2.5: %s, Khí Gas: %s",
                            data.temp, data.humi, data.dust, data.mq135
                    );
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        addMessage("Xin chào! Tôi là Trợ lý AI kết nối trực tiếp với trạm đo đạc. Bạn cần tư vấn gì về chất lượng không khí hiện tại?", false);

        btnSend.setOnClickListener(v -> {
            String text = edtMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                addMessage(text, true);
                edtMessage.setText("");
                callGeminiAPI(text);
            }
        });
    }

    private void addMessage(String text, boolean isUser) {
        messageList.add(new Message(text, isUser));
        adapter.notifyItemInserted(messageList.size() - 1);
        rvChat.scrollToPosition(messageList.size() - 1);
    }

    private void callGeminiAPI(String promptText) {
        int typingIndex = messageList.size();
        addMessage("AI đang phân tích dữ liệu...", false);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            String result = null;
            try {
                // CHIẾN THUẬT 1: Chuyển sang dùng cổng v1 (Ổn định và miễn phí 100%)
                URL url = new URL("https://generativelanguage.googleapis.com/v1/models/gemini-1.5-flash:generateContent?key=" + GEMINI_API_KEY);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                String fullPrompt = "Đóng vai chuyên gia môi trường. Dữ liệu trạm đang đo được là: [" + currentEnvironmentStatus + "]. Dựa vào đó trả lời: " + promptText;

                JSONObject part = new JSONObject();
                part.put("text", fullPrompt);
                JSONArray partsArray = new JSONArray();
                partsArray.put(part);

                JSONObject content = new JSONObject();
                content.put("parts", partsArray);
                JSONArray contentsArray = new JSONArray();
                contentsArray.put(content);

                JSONObject jsonBody = new JSONObject();
                jsonBody.put("contents", contentsArray);

                OutputStream os = conn.getOutputStream();
                os.write(jsonBody.toString().getBytes("UTF-8"));
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) response.append(line);
                    in.close();

                    JSONObject jsonResponse = new JSONObject(response.toString());
                    result = jsonResponse.getJSONArray("candidates")
                            .getJSONObject(0).getJSONObject("content")
                            .getJSONArray("parts").getJSONObject(0)
                            .getString("text").replace("*", "");
                } else {
                    // CHIẾN THUẬT 2: Nếu Google từ chối, tự động nhảy sang AI Offline
                    Log.e("LoiGemini", "Google API từ chối (Mã lỗi " + responseCode + "). Tự động kích hoạt AI Backup!");
                    result = generateOfflineFallback(currentEnvironmentStatus);
                }
            } catch (Exception e) {
                // Mất mạng hoặc lỗi luồng cũng sẽ dùng AI Offline cứu cánh
                Log.e("LoiGemini", "Lỗi mạng hoặc lỗi hệ thống. Tự động kích hoạt AI Backup!", e);
                result = generateOfflineFallback(currentEnvironmentStatus);
            }

            final String finalResult = result;

            handler.post(() -> {
                messageList.remove(typingIndex);
                adapter.notifyItemRemoved(typingIndex);
                addMessage(finalResult, false);
            });
        });
    }

    // BỘ NÃO DỰ PHÒNG: Phân tích số liệu cực mượt không cần mạng Google
    private String generateOfflineFallback(String currentStatus) {
        boolean isHot = currentStatus.contains("Nhiệt độ: 3") || currentStatus.contains("Nhiệt độ: 4");
        boolean isDusty = currentStatus.contains("Bụi mịn PM2.5: 5") || currentStatus.contains("Bụi mịn PM2.5: 6") || currentStatus.contains("Bụi mịn PM2.5: 7") || currentStatus.contains("Bụi mịn PM2.5: 8") || currentStatus.contains("Bụi mịn PM2.5: 9");

        StringBuilder advice = new StringBuilder("Dựa trên hệ thống phân tích nội bộ từ thông số trạm:\n\n");

        if (isHot) {
            advice.append("🔥 Thời tiết hiện tại đang rất nóng. Bạn cần hạn chế hoạt động mạnh ngoài trời và nhớ bổ sung nhiều nước.\n");
        } else {
            advice.append("🌤️ Nhiệt độ đang ở mức mát mẻ, rất lý tưởng để ra ngoài.\n");
        }

        if (isDusty) {
            advice.append("😷 Cảnh báo: Bụi mịn PM2.5 đang ở ngưỡng cần chú ý. Đừng quên đeo khẩu trang y tế để bảo vệ hô hấp nhé!\n");
        } else {
            advice.append("🍃 Chất lượng không khí đang rất trong lành.\n");
        }

        return advice.toString();
    }

    // --- CLASS NỘI BỘ ---
    class Message {
        String text; boolean isUser;
        public Message(String text, boolean isUser) { this.text = text; this.isUser = isUser; }
    }

    class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {
        List<Message> list;
        public ChatAdapter(List<Message> list) { this.list = list; }
        @NonNull @Override
        public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ChatViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false));
        }
        @Override
        public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
            Message msg = list.get(position);
            if (msg.isUser) {
                holder.layoutUser.setVisibility(View.VISIBLE);
                holder.layoutBot.setVisibility(View.GONE);
                holder.tvUserMessage.setText(msg.text);
            } else {
                holder.layoutUser.setVisibility(View.GONE);
                holder.layoutBot.setVisibility(View.VISIBLE);
                holder.tvBotMessage.setText(msg.text);
            }
        }
        @Override public int getItemCount() { return list.size(); }
        class ChatViewHolder extends RecyclerView.ViewHolder {
            View layoutUser, layoutBot;
            TextView tvUserMessage, tvBotMessage;
            public ChatViewHolder(@NonNull View v) {
                super(v);
                layoutUser = v.findViewById(R.id.layoutUser);
                layoutBot = v.findViewById(R.id.layoutBot);
                tvUserMessage = v.findViewById(R.id.tvUserMessage);
                tvBotMessage = v.findViewById(R.id.tvBotMessage);
            }
        }
    }
}