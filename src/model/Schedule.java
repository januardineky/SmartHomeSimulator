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
    private String hari;
    private LocalTime jamMulai;
    private LocalTime jamSelesai;
    private boolean aktif;

    public Schedule(String hari, LocalTime jamMulai, LocalTime jamSelesai, boolean aktif) throws InvalidInputException {
        if (jamMulai == null || jamSelesai == null || !jamSelesai.isAfter(jamMulai)) {
            throw new InvalidInputException("Jam selesai harus lebih lambat dari jam mulai.");
        }
        this.hari = hari;
        this.jamMulai = jamMulai;
        this.jamSelesai = jamSelesai;
        this.aktif = aktif;
    }

    public boolean isBentrokDengan(Schedule other) {
        if (!this.aktif || !other.aktif) {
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
}
