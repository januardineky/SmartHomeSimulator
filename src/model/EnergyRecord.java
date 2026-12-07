/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author Januardi Neky Putra
 */
public class EnergyRecord {
    private double durasi;
    private double kWh;
    private double biaya;

    public void hitungEnergi(double dayaWatt, double durasiJam, double tarifPerKwh) {
        if (Double.isNaN(dayaWatt) || Double.isInfinite(dayaWatt) || dayaWatt < 0
                || Double.isNaN(durasiJam) || Double.isInfinite(durasiJam) || durasiJam <= 0
                || Double.isNaN(tarifPerKwh) || Double.isInfinite(tarifPerKwh) || tarifPerKwh < 0) {
            throw new IllegalArgumentException("Nilai daya, durasi, dan tarif harus berupa angka valid.");
        }
        this.durasi = durasiJam;
        this.kWh = (dayaWatt * durasiJam) / 1000.0;
        this.biaya = this.kWh * tarifPerKwh;
    }

    public double getDurasi() { return durasi; }
    public double getKWh() { return kWh; }
    public double getBiaya() { return biaya; }
}