package com.example.tramquantrac.models;

public class CurrentData {
    // Phải để public và tên biến phải khớp 100% với Firebase
    public Double dust;
    public Double humi;
    public Double mq135;
    public Double temp;
    public String time;

    // Firebase bắt buộc phải có constructor rỗng
    public CurrentData() {
    }

    // Constructor đầy đủ
    public CurrentData(Double dust, Double humi, Double mq135, Double temp, String time) {
        this.dust = dust;
        this.humi = humi;
        this.mq135 = mq135;
        this.temp = temp;
        this.time = time;
    }
}