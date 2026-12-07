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
        this.namaRumah = (namaRumah != null && !namaRumah.trim().isEmpty()) ? namaRumah.trim() : "Smart Home";
        setBatasDaya(batasDaya);
        if (Double.isNaN(tarifPerKwh) || Double.isInfinite(tarifPerKwh) || tarifPerKwh <= 0) {
            throw new IllegalArgumentException("Tarif per kWh harus lebih dari 0.");
        }
        this.tarifPerKwh = tarifPerKwh;
        this.modeHematAktif = false;
        this.daftarRuangan = new ArrayList<>();
        this.daftarAturan = new ArrayList<>();
        this.riwayatLog = new ArrayList<>();
        this.kondisiLingkungan = new EnvironmentCondition(27.0, "Terang", false);
    }

    public void tambahRuangan(User user, Room room) throws InvalidInputException {
        if (user == null || !user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menambah ruangan.");
        }
        if (room == null) {
            throw new InvalidInputException("Ruangan tidak boleh kosong.");
        }
        for (Room r : daftarRuangan) {
            if (r.getNamaRuangan().equalsIgnoreCase(room.getNamaRuangan())) {
                throw new InvalidInputException("Ruangan '" + room.getNamaRuangan() + "' sudah ada.");
            }
        }
        daftarRuangan.add(room);
        catatLog("Ruangan ditambahkan: " + room.getNamaRuangan());
    }

    public void ubahNamaRuangan(User user, Room room, String namaBaru) throws InvalidInputException {
        if (user == null || !user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat mengubah ruangan.");
        }
        if (room == null || namaBaru == null || namaBaru.trim().isEmpty()) {
            throw new InvalidInputException("Nama ruangan baru tidak boleh kosong.");
        }
        String bersih = namaBaru.trim();
        for (Room r : daftarRuangan) {
            if (r != room && r.getNamaRuangan().equalsIgnoreCase(bersih)) {
                throw new InvalidInputException("Ruangan dengan nama '" + bersih + "' sudah ada.");
            }
        }
        String namaLama = room.getNamaRuangan();
        room.setNamaRuangan(bersih);
        catatLog("Ruangan '" + namaLama + "' diubah menjadi '" + room.getNamaRuangan() + "'.");
    }

    public void hapusRuangan(User user, Room room) throws InvalidInputException {
        if (user == null || !user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menghapus ruangan.");
        }
        if (room == null) return;
        if (room.hasPerangkatDenganJadwalAktif()) {
            throw new InvalidInputException("Ruangan '" + room.getNamaRuangan() + "' tidak dapat dihapus karena masih memiliki perangkat dengan jadwal aktif.");
        }
        for (Device d : room.getDaftarPerangkat()) {
            hapusAturanUntukPerangkat(d);
        }
        daftarRuangan.remove(room);
        catatLog("Ruangan dihapus: " + room.getNamaRuangan());
    }

    public void hapusAturanUntukPerangkat(Device device) {
        if (device == null) return;
        daftarAturan.removeIf(r -> r.getPerangkatTarget() == device);
    }

    public void tambahAturan(User user, AutomationRule rule) throws InvalidInputException {
        if (user == null || !user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menambah aturan otomatisasi.");
        }
        tambahAturan(rule);
    }

    public void tambahAturan(AutomationRule rule) {
        if (rule == null) return;
        daftarAturan.add(rule);
        catatLog("Aturan otomatisasi ditambahkan: " + rule.getNamaAturan());
    }

    // Method khusus untuk StorageManager agar tidak menduplikasi log saat memuat data
    public void muatRuanganTanpaLog(Room room) {
        if (room != null) daftarRuangan.add(room);
    }

    public void muatAturanTanpaLog(AutomationRule rule) {
        if (rule != null) daftarAturan.add(rule);
    }

    public void setModeHematTanpaLog(boolean aktif) {
        this.modeHematAktif = aktif;
    }

    public void tambahLogLangsung(ActivityLog log) {
        if (log != null) riwayatLog.add(log);
    }

    public void catatLog(String aktivitas) {
        riwayatLog.add(new ActivityLog(aktivitas));
    }

    public void aktifkanModeHemat(boolean aktif) {
        this.modeHematAktif = aktif;
        if (aktif) {
            catatLog("Mode Hemat Energi DIAKTIFKAN.");
            for (Room room : daftarRuangan) {
                for (Device device : room.getDaftarPerangkat()) {
                    boolean nyalaSebelum = device.isStatus();
                    int suhuSebelum = (device instanceof AirConditioner)
                            ? ((AirConditioner) device).getSuhuTarget() : -1;

                    device.terapkanModeHemat();

                    if (nyalaSebelum && !device.isStatus()) {
                        catatLog("Auto-OFF (Mode Hemat): " + device.getNamaPerangkat() + " di " + room.getNamaRuangan() + " dimatikan.");
                    } else if (device instanceof AirConditioner) {
                        int suhuSesudah = ((AirConditioner) device).getSuhuTarget();
                        if (suhuSesudah != suhuSebelum) {
                            catatLog("Mode Hemat: Suhu " + device.getNamaPerangkat() + " disesuaikan dari " + suhuSebelum + "°C ke " + suhuSesudah + "°C.");
                        }
                    }
                }
            }
        } else {
            catatLog("Mode Hemat Energi DINONAKTIFKAN.");
        }
    }

    public void jalankanOtomatisasi() {
        for (AutomationRule rule : daftarAturan) {
            try {
                if (rule.evaluasiKondisi(kondisiLingkungan)) {
                    rule.eksekusiAksi(modeHematAktif);
                    catatLog("Otomatisasi [" + rule.getNamaAturan() + "] berhasil dijalankan pada " + rule.getPerangkatTarget().getNamaPerangkat());
                }
            } catch (Exception e) {
                catatLog("Otomatisasi [" + rule.getNamaAturan() + "] GAGAL: " + e.getMessage());
            }
        }
        tanganiOverloadDaya();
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
        if (cekOverloadDaya()) {
            catatLog("PERINGATAN: Daya masih overload (" + hitungTotalDayaAktif() + " W) karena perangkat menyala yang tersisa bersifat esensial/error.");
        }
    }

    public String getNamaRumah() { return namaRumah; }
    public double getBatasDaya() { return batasDaya; }

    public void setBatasDaya(double batasDaya) {
        if (Double.isNaN(batasDaya) || Double.isInfinite(batasDaya) || batasDaya <= 0) {
            throw new IllegalArgumentException("Batas daya harus lebih dari 0 Watt.");
        }
        this.batasDaya = batasDaya;
    }

    public double getTarifPerKwh() { return tarifPerKwh; }
    public boolean isModeHematAktif() { return modeHematAktif; }
    public List<Room> getDaftarRuangan() { return daftarRuangan; }
    public List<AutomationRule> getDaftarAturan() { return daftarAturan; }
    public List<ActivityLog> getRiwayatLog() { return riwayatLog; }
    public EnvironmentCondition getKondisiLingkungan() { return kondisiLingkungan; }
}
