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

public class Lamp extends Device {
    private int kecerahan; // 0 - 100%

    public Lamp(String namaPerangkat, double dayaWatt, boolean esensial, int kecerahan) {
        super(namaPerangkat, dayaWatt, esensial);
        if (kecerahan < 0 || kecerahan > 100) {
            throw new IllegalArgumentException("Kecerahan harus di antara 0 hingga 100%.");
        }
        this.kecerahan = kecerahan;
    }

    public int getKecerahan() { return kecerahan; }

    public void setKecerahan(int kecerahan) throws DeviceErrorException, InvalidInputException {
        if (kondisiError) {
            throw new DeviceErrorException("Lampu " + namaPerangkat + " sedang error.");
        }
        if (kecerahan < 0 || kecerahan > 100) {
            throw new InvalidInputException("Kecerahan harus di antara 0 hingga 100%.");
        }
        this.kecerahan = kecerahan;
    }

    @Override
    public void terapkanModeHemat() {
        if (this.status && !this.esensial && !this.kondisiError) {
            this.status = false;
        }
    }

    @Override
    public String getInfoPengaturan() {
        return "Kecerahan: " + kecerahan + "%";
    }
}
