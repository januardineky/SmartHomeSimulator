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

public class Television extends Device {
    private int volume; // 0 - 100%

    public Television(String namaPerangkat, double dayaWatt, boolean esensial, int volume) {
        super(namaPerangkat, dayaWatt, esensial);
        if (volume < 0 || volume > 100) {
            throw new IllegalArgumentException("Volume TV harus di antara 0 hingga 100%.");
        }
        this.volume = volume;
    }

    public int getVolume() {
        return volume;
    }

    public void setVolume(int volume) throws DeviceErrorException, InvalidInputException {
        if (kondisiError) {
            throw new DeviceErrorException("TV " + namaPerangkat + " sedang error.");
        }
        if (volume < 0 || volume > 100) {
            throw new InvalidInputException("Volume TV harus di antara 0 hingga 100%.");
        }
        this.volume = volume;
    }

    @Override
    public void terapkanModeHemat() {
        if (this.status && !this.esensial && !this.kondisiError) {
            this.status = false;
        }
    }

    @Override
    public String getInfoPengaturan() {
        return "Volume: " + volume + "%";
    }
}
