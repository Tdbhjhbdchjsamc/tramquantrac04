package com.example.tramquantrac.models;

public class Station {
    // Các thuộc tính bám sát cấu trúc JSON trên Firebase
    private String name;
    private String status;
    private String type;

    // 1. Constructor rỗng (Bắt buộc phải có để Firebase có thể tự động đọc dữ liệu)
    public Station() {
    }

    // 2. Constructor có tham số để khởi tạo nhanh đối tượng
    public Station(String name, String status, String type) {
        this.name = name;
        this.status = status;
        this.type = type;
    }

    // 3. Các hàm Getter và Setter để truy xuất dữ liệu an toàn (Tính đóng gói)
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}