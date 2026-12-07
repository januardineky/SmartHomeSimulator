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
    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
    private LocalDateTime waktu;
    private String aktivitas;

    public ActivityLog(String aktivitas) {
        this(LocalDateTime.now(), aktivitas);
    }

    public ActivityLog(LocalDateTime waktu, String aktivitas) {
        this.waktu = (waktu != null) ? waktu : LocalDateTime.now();
        this.aktivitas = (aktivitas != null) ? aktivitas : "";
    }

    public String formatLog() {
        return "[" + waktu.format(FORMATTER) + "] " + aktivitas;
    }

    public LocalDateTime getWaktu() { return waktu; }
    public String getAktivitas() { return aktivitas; }
}
