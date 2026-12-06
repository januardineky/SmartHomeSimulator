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
        this.namaRuangan = namaRuangan;
        this.daftarPerangkat = new ArrayList<>();
    }

    public void tambahPerangkat(User user, Device device) throws InvalidInputException {
        if (!user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menambah perangkat.");
        }
        daftarPerangkat.add(device);
    }

    public void hapusPerangkat(User user, Device device) throws InvalidInputException {
        if (!user.isAdministrator()) {
            throw new InvalidInputException("Hanya Administrator yang dapat menghapus perangkat.");
        }
        if (device.hasJadwalAktif()) {
            throw new InvalidInputException("Perangkat " + device.getNamaPerangkat() + " tidak dapat dihapus karena masih memiliki jadwal aktif.");
        }
        daftarPerangkat.remove(device);
    }
    
    public void setNamaRuangan(String namaRuangan) {
        this.namaRuangan = namaRuangan;
    }

    public String getNamaRuangan() { return namaRuangan; }
    public List<Device> getDaftarPerangkat() { return daftarPerangkat; }

    @Override
    public String toString() {
        return namaRuangan;
    }
}
