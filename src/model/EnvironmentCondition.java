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
        this.suhu = suhu;
        this.cahaya = cahaya;
        this.gerakan = gerakan;
    }

    public void ubahKondisi(double suhu, String cahaya, boolean gerakan) {
        this.suhu = suhu;
        this.cahaya = cahaya;
        this.gerakan = gerakan;
    }

    public double getSuhu() { return suhu; }
    public String getCahaya() { return cahaya; }
    public boolean isGerakan() { return gerakan; }
}