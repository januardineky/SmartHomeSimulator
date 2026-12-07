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

public class Fan extends Device {
    private int kecepatan; // Level 1 - 5

    public Fan(String namaPerangkat, double dayaWatt, boolean esensial, int kecepatan) {
        super(namaPerangkat, dayaWatt, esensial);
        if (kecepatan < 1 || kecepatan > 5) {
            throw new IllegalArgumentException("Kecepatan kipas harus di antara level 1 hingga 5.");
        }
        this.kecepatan = kecepatan;
    }

    public int getKecepatan() { return kecepatan; }

    public void setKecepatan(int kecepatan) throws DeviceErrorException, InvalidInputException {
        if (kondisiError) {
            throw new DeviceErrorException("Kipas " + namaPerangkat + " sedang error.");
        }
        if (kecepatan < 1 || kecepatan > 5) {
            throw new InvalidInputException("Kecepatan kipas harus di antara level 1 hingga 5.");
        }
        this.kecepatan = kecepatan;
    }

    @Override
    public void terapkanModeHemat() {
        if (this.status && !this.esensial && !this.kondisiError) {
            this.status = false;
        }
    }

    @Override
    public String getInfoPengaturan() {
        return "Kecepatan: Level " + kecepatan;
    }
}
