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

public class AirConditioner extends Device {
    private int suhuTarget; // 16 - 30°C

    public AirConditioner(String namaPerangkat, double dayaWatt, boolean esensial, int suhuTarget) {
        super(namaPerangkat, dayaWatt, esensial);
        if (suhuTarget < 16 || suhuTarget > 30) {
            throw new IllegalArgumentException("Suhu target AC harus di antara 16 hingga 30°C.");
        }
        this.suhuTarget = suhuTarget;
    }

    public int getSuhuTarget() { return suhuTarget; }

    public void setSuhuTarget(int suhuTarget) throws DeviceErrorException, InvalidInputException {
        if (kondisiError) {
            throw new DeviceErrorException("AC " + namaPerangkat + " sedang error.");
        }
        if (suhuTarget < 16 || suhuTarget > 30) {
            throw new InvalidInputException("Suhu target AC harus di antara 16 hingga 30°C.");
        }
        this.suhuTarget = suhuTarget;
    }

    @Override
    public void terapkanModeHemat() {
        if (this.status && !this.kondisiError && this.suhuTarget < 25) {
            this.suhuTarget = 25;
        }
    }

    @Override
    public String getInfoPengaturan() {
        return "Suhu Target: " + suhuTarget + "°C";
    }
}
