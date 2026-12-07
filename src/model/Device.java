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
import exception.ScheduleConflictException;
import java.util.ArrayList;
import java.util.List;

public abstract class Device {
    protected String namaPerangkat;
    protected boolean status;
    protected boolean kondisiError;
    protected double dayaWatt;
    protected boolean esensial;
    protected List<Schedule> daftarJadwal;
    protected List<EnergyRecord> riwayatEnergi;

    public Device(String namaPerangkat, double dayaWatt, boolean esensial) {
        setNamaPerangkat(namaPerangkat);
        setDayaWatt(dayaWatt);
        this.esensial = esensial;
        this.status = false;
        this.kondisiError = false;
        this.daftarJadwal = new ArrayList<>();
        this.riwayatEnergi = new ArrayList<>();
    }

    public void nyalakan() throws DeviceErrorException {
        if (kondisiError) {
            throw new DeviceErrorException("Perangkat " + namaPerangkat + " sedang error dan tidak dapat dinyalakan.");
        }
        this.status = true;
    }

    public void matikan() throws DeviceErrorException {
        if (kondisiError) {
            throw new DeviceErrorException("Perangkat " + namaPerangkat + " sedang error dan tidak dapat dimatikan.");
        }
        this.status = false;
    }

    public boolean cekBentrokJadwal(Schedule jadwalBaru) {
        for (Schedule s : daftarJadwal) {
            if (s.isBentrokDengan(jadwalBaru)) {
                return true;
            }
        }
        return false;
    }

    public void tambahJadwal(Schedule jadwalBaru) throws ScheduleConflictException, DeviceErrorException {
        if (kondisiError) {
            throw new DeviceErrorException("Perangkat " + namaPerangkat + " sedang ERROR dan tidak tersedia untuk dijadwalkan.");
        }
        if (jadwalBaru == null) {
            throw new IllegalArgumentException("Jadwal tidak boleh kosong.");
        }
        if (cekBentrokJadwal(jadwalBaru)) {
            throw new ScheduleConflictException("Jadwal bentrok dengan jadwal aktif lain pada " + namaPerangkat);
        }
        daftarJadwal.add(jadwalBaru);
    }

    public boolean hasJadwalAktif() {
        for (Schedule s : daftarJadwal) {
            if (s.isAktif()) return true;
        }
        return false;
    }

    public void catatEnergi(double durasiJam, double tarifPerKwh) {
        EnergyRecord record = new EnergyRecord();
        record.hitungEnergi(this.dayaWatt, durasiJam, tarifPerKwh);
        riwayatEnergi.add(record);
    }

    public void setNamaPerangkat(String namaPerangkat) {
        if (namaPerangkat == null || namaPerangkat.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama perangkat tidak boleh kosong.");
        }
        this.namaPerangkat = namaPerangkat.trim();
    }

    public void setDayaWatt(double dayaWatt) {
        if (Double.isNaN(dayaWatt) || Double.isInfinite(dayaWatt) || dayaWatt <= 0) {
            throw new IllegalArgumentException("Daya perangkat harus lebih dari 0 Watt.");
        }
        this.dayaWatt = dayaWatt;
    }

    public abstract void terapkanModeHemat();
    public abstract String getInfoPengaturan();

    public String getNamaPerangkat() { return namaPerangkat; }
    public boolean isStatus() { return status; }
    public boolean isKondisiError() { return kondisiError; }

    public void setKondisiError(boolean kondisiError) {
        this.kondisiError = kondisiError;
        if (kondisiError) {
            this.status = false; // Perangkat error otomatis mati agar tidak menyumbang daya aktif
        }
    }

    public double getDayaWatt() { return dayaWatt; }
    public boolean isEsensial() { return esensial; }
    public void setEsensial(boolean esensial) { this.esensial = esensial; }
    public List<Schedule> getDaftarJadwal() { return daftarJadwal; }
    public List<EnergyRecord> getRiwayatEnergi() { return riwayatEnergi; }

    @Override
    public String toString() {
        return namaPerangkat;
    }
}
