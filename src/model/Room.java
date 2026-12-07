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
import java.util.ArrayList;
import java.util.List;

public class Room {
    private String namaRuangan;
    private List<Device> daftarPerangkat;

    public Room(String namaRuangan) {
        setNamaRuangan(namaRuangan);
        this.daftarPerangkat = new ArrayList<>();
    }

    public void tambahPerangkat(User user, Device device) throws InvalidInputException {
        if (user == null || !user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menambah perangkat.");
        }
        if (device == null) {
            throw new InvalidInputException("Perangkat tidak boleh kosong.");
        }
        for (Device d : daftarPerangkat) {
            if (d.getNamaPerangkat().equalsIgnoreCase(device.getNamaPerangkat())) {
                throw new InvalidInputException("Perangkat '" + device.getNamaPerangkat() + "' sudah ada di ruangan " + namaRuangan + ".");
            }
        }
        daftarPerangkat.add(device);
    }

    public void hapusPerangkat(User user, Device device) throws InvalidInputException {
        if (user == null || !user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menghapus perangkat.");
        }
        if (device == null) return;
        if (device.hasJadwalAktif()) {
            throw new InvalidInputException("Perangkat " + device.getNamaPerangkat() + " tidak dapat dihapus karena masih memiliki jadwal aktif.");
        }
        daftarPerangkat.remove(device);
    }

    public boolean hasPerangkatDenganJadwalAktif() {
        for (Device d : daftarPerangkat) {
            if (d.hasJadwalAktif()) return true;
        }
        return false;
    }

    public void setNamaRuangan(String namaRuangan) {
        if (namaRuangan == null || namaRuangan.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama ruangan tidak boleh kosong.");
        }
        this.namaRuangan = namaRuangan.trim();
    }

    public String getNamaRuangan() { return namaRuangan; }
    public List<Device> getDaftarPerangkat() { return daftarPerangkat; }

    @Override
    public String toString() {
        return namaRuangan;
    }
}
