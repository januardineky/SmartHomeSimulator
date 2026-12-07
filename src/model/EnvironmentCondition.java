/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author Januardi Neky Putra
 */
public class EnvironmentCondition {
    private double suhu;
    private String cahaya;
    private boolean gerakan;

    public EnvironmentCondition(double suhu, String cahaya, boolean gerakan) {
        ubahKondisi(suhu, cahaya, gerakan);
    }

    public void ubahKondisi(double suhu, String cahaya, boolean gerakan) {
        if (Double.isNaN(suhu) || Double.isInfinite(suhu) || suhu < -50 || suhu > 100) {
            throw new IllegalArgumentException("Suhu lingkungan harus di antara -50 hingga 100°C.");
        }
        String cahayaBersih = (cahaya != null) ? cahaya.trim() : "";
        if (!"Terang".equalsIgnoreCase(cahayaBersih) && !"Gelap".equalsIgnoreCase(cahayaBersih)) {
            throw new IllegalArgumentException("Kondisi cahaya harus 'Terang' atau 'Gelap'.");
        }
        this.suhu = suhu;
        this.cahaya = "Terang".equalsIgnoreCase(cahayaBersih) ? "Terang" : "Gelap";
        this.gerakan = gerakan;
    }

    public double getSuhu() { return suhu; }
    public String getCahaya() { return cahaya; }
    public boolean isGerakan() { return gerakan; }
}