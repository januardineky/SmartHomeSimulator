/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author Januardi Neky Putra
 */
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ActivityLog {
    private LocalDateTime waktu;
    private String aktivitas;

    public ActivityLog(String aktivitas) {
        this.waktu = LocalDateTime.now();
        this.aktivitas = aktivitas;
    }

    public String formatLog() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
        return "[" + waktu.format(formatter) + "] " + aktivitas;
    }

    public LocalDateTime getWaktu() { return waktu; }
    public String getAktivitas() { return aktivitas; }
}
