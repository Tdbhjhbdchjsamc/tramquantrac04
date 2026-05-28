package com.example.tramquantrac.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.example.tramquantrac.R;
import com.example.tramquantrac.activities.MainActivity;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);

        // Lấy tiêu đề và nội dung từ Firebase gửi về
        String title = message.getNotification() != null ? message.getNotification().getTitle() : "Cảnh báo Môi Trường";
        String body = message.getNotification() != null ? message.getNotification().getBody() : "Bạn có một thông báo mới!";

        sendNotification(title, body);
    }

    private void sendNotification(String title, String messageBody) {
        // TẠO INTENT ĐỂ MỞ APP KHI BẤM VÀO THÔNG BÁO
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        // Đính kèm "tấm vé" để MainActivity biết là phải mở trang Notification
        intent.putExtra("OPEN_FRAGMENT", "NOTIFICATION");

        // PendingIntent bọc lại lệnh mở App
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0 /* Request code */, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT);

        String channelId = "TRAM_QUAN_TRAC_CHANNEL";
        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        // Thiết kế khung thông báo hiện lên màn hình
        NotificationCompat.Builder notificationBuilder =
                new NotificationCompat.Builder(this, channelId)
                        .setSmallIcon(android.R.drawable.ic_dialog_alert) // Bạn có thể thay bằng icon app của bạn (VD: R.drawable.ic_logo)
                        .setContentTitle(title)
                        .setContentText(messageBody)
                        .setAutoCancel(true)
                        .setSound(defaultSoundUri)
                        .setPriority(NotificationCompat.PRIORITY_HIGH) // Ưu tiên cao để popup trượt xuống
                        .setContentIntent(pendingIntent);

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Code bắt buộc cho Android 8.0 trở lên: Phải có Notification Channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId,
                    "Kênh cảnh báo môi trường",
                    NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        // Bắn thông báo ra màn hình
        notificationManager.notify(0 /* ID of notification */, notificationBuilder.build());
    }
}