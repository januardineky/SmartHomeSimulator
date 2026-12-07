/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author Januardi Neky Putra
 */
import exception.InvalidInputException;
import java.time.LocalTime;

public class Schedule {
    private static final String[] HARI_VALID = {
        "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
    };

    private String hari;
    private LocalTime jamMulai;
    private LocalTime jamSelesai;
    private boolean aktif;
    private boolean sedangBerjalanOlehJadwal;

    public Schedule(String hari, LocalTime jamMulai, LocalTime jamSelesai, boolean aktif) throws InvalidInputException {
        if (hari == null || hari.trim().isEmpty()) {
            throw new InvalidInputException("Hari jadwal tidak boleh kosong.");
        }
        String hariNormal = normalisasiHari(hari.trim());
        if (hariNormal == null) {
            throw new InvalidInputException("Hari tidak valid! Gunakan: Senin, Selasa, Rabu, Kamis, Jumat, Sabtu, atau Minggu.");
        }
        if (jamMulai == null || jamSelesai == null || !jamSelesai.isAfter(jamMulai)) {
            throw new InvalidInputException("Jam selesai harus lebih lambat dari jam mulai.");
        }
        this.hari = hariNormal;
        this.jamMulai = jamMulai;
        this.jamSelesai = jamSelesai;
        this.aktif = aktif;
        this.sedangBerjalanOlehJadwal = false;
    }

    private static String normalisasiHari(String input) {
        for (String h : HARI_VALID) {
            if (h.equalsIgnoreCase(input)) return h;
        }
        return null;
    }

    public boolean isBentrokDengan(Schedule other) {
        if (other == null || !this.aktif || !other.aktif) {
            return false;
        }
        if (!this.hari.equalsIgnoreCase(other.hari)) {
            return false;
        }
        return this.jamMulai.isBefore(other.jamSelesai) && other.jamMulai.isBefore(this.jamSelesai);
    }

    public String getHari() { return hari; }
    public LocalTime getJamMulai() { return jamMulai; }
    public LocalTime getJamSelesai() { return jamSelesai; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public boolean isSedangBerjalanOlehJadwal() { return sedangBerjalanOlehJadwal; }
    public void setSedangBerjalanOlehJadwal(boolean sedangBerjalanOlehJadwal) {
        this.sedangBerjalanOlehJadwal = sedangBerjalanOlehJadwal;
    }
}
