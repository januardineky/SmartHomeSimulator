/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author Januardi Neky Putra
 */
import exception.DeviceErrorException;
import exception.InvalidInputException;
import java.util.ArrayList;
import java.util.List;

public class SmartHome {
    private String namaRumah;
    private double batasDaya;
    private double tarifPerKwh;
    private boolean modeHematAktif;
    private List<Room> daftarRuangan;
    private List<AutomationRule> daftarAturan;
    private List<ActivityLog> riwayatLog;
    private EnvironmentCondition kondisiLingkungan;

    public SmartHome(String namaRumah, double batasDaya, double tarifPerKwh) {
        this.namaRumah = namaRumah;
        this.batasDaya = batasDaya;
        this.tarifPerKwh = tarifPerKwh;
        this.modeHematAktif = false;
        this.daftarRuangan = new ArrayList<>();
        this.daftarAturan = new ArrayList<>();
        this.riwayatLog = new ArrayList<>();
        this.kondisiLingkungan = new EnvironmentCondition(27.0, "Terang", false);
    }

    public void tambahRuangan(User user, Room room) throws InvalidInputException {
        if (!user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menambah ruangan.");
        }
        daftarRuangan.add(room);
        catatLog("Ruangan ditambahkan: " + room.getNamaRuangan());
    }

    public void hapusRuangan(User user, Room room) throws InvalidInputException {
        if (!user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menghapus ruangan.");
        }
        daftarRuangan.remove(room);
        catatLog("Ruangan dihapus: " + room.getNamaRuangan());
    }

    public void tambahAturan(AutomationRule rule) {
        daftarAturan.add(rule);
        catatLog("Aturan otomatisasi ditambahkan: " + rule.getNamaAturan());
    }

    public void catatLog(String aktivitas) {
        riwayatLog.add(new ActivityLog(aktivitas));
    }

    public void aktifkanModeHemat(boolean aktif) {
    this.modeHematAktif = aktif;
        if (aktif) {
            catatLog("Mode Hemat diaktifkan. Mematikan perangkat non-esensial...");
            for (Room room : daftarRuangan) {
                for (Device device : room.getDaftarPerangkat()) {
                    if (device.isStatus() && !device.isEsensial()) {
                        try {
                            device.matikan();
                            catatLog("Auto-OFF (Mode Hemat): " + device.getNamaPerangkat() + " di " + room.getNamaRuangan() + " dimatikan.");
                        } catch (DeviceErrorException e) {
                            catatLog("Gagal Auto-OFF (Mode Hemat): " + e.getMessage());
                        }
                    }
                }
            }
        } else {
            catatLog("Mode Hemat dinonaktifkan.");
        }
    }

    public void jalankanOtomatisasi() {
        for (AutomationRule rule : daftarAturan) {
            if (rule.evaluasiKondisi(kondisiLingkungan)) {
                try {
                    rule.eksekusiAksi(modeHematAktif);
                    catatLog("Otomatisasi [" + rule.getNamaAturan() + "] berhasil dijalankan pada " + rule.getPerangkatTarget().getNamaPerangkat());
                } catch (Exception e) {
                    catatLog("Otomatisasi [" + rule.getNamaAturan() + "] GAGAL: " + e.getMessage());
                }
            }
        }
        if (cekOverloadDaya()) {
            catatLog("PERINGATAN: Total daya aktif melebihi batas daya (" + batasDaya + " Watt)!");
        }
    }

    public double hitungTotalDayaAktif() {
        double total = 0;
        for (Room room : daftarRuangan) {
            for (Device device : room.getDaftarPerangkat()) {
                if (device.isStatus()) {
                    total += device.getDayaWatt();
                }
            }
        }
        return total;
    }

    public boolean cekOverloadDaya() {
        return hitungTotalDayaAktif() > batasDaya;
    }
    
    public void tanganiOverloadDaya() {
        if (!cekOverloadDaya()) {
            return;
        }
        catatLog("PERINGATAN OVERLOAD: Total daya (" + hitungTotalDayaAktif() + " W) melebihi batas (" + batasDaya + " W). Mematikan perangkat non-esensial...");
        for (Room room : daftarRuangan) {
            for (Device device : room.getDaftarPerangkat()) {
                if (!cekOverloadDaya()) {
                    break;
                }
                if (device.isStatus() && !device.isEsensial()) {
                    try {
                        device.matikan();
                        catatLog("Auto-OFF (Overload): " + device.getNamaPerangkat() + " di " + room.getNamaRuangan() + " dimatikan.");
                    } catch (DeviceErrorException e) {
                        catatLog("Gagal Auto-OFF (Overload): " + e.getMessage());
                    }
                }
            }
        }
    }

    public String getNamaRumah() { return namaRumah; }
    public double getBatasDaya() { return batasDaya; }
    public void setBatasDaya(double batasDaya) { this.batasDaya = batasDaya; }
    public double getTarifPerKwh() { return tarifPerKwh; }
    public boolean isModeHematAktif() { return modeHematAktif; }
    public List<Room> getDaftarRuangan() { return daftarRuangan; }
    public List<AutomationRule> getDaftarAturan() { return daftarAturan; }
    public List<ActivityLog> getRiwayatLog() { return riwayatLog; }
    public EnvironmentCondition getKondisiLingkungan() { return kondisiLingkungan; }
}
