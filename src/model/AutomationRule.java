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

public class AutomationRule {
    private String namaAturan;
    private String parameter;   // "suhu", "cahaya", atau "gerakan"
    private String operator;    // ">", "<", atau "=="
    private String nilaiAmbang; // misal: "30", "Gelap", atau "true"
    private String aksi;        // "NYALAKAN" atau "MATIKAN"
    private Device perangkatTarget;
    private boolean aktif;

    public AutomationRule(String namaAturan, String parameter, String operator, String nilaiAmbang, String aksi, Device perangkatTarget) {
        this.namaAturan = namaAturan;
        this.parameter = parameter;
        this.operator = operator;
        this.nilaiAmbang = nilaiAmbang;
        this.aksi = aksi;
        this.perangkatTarget = perangkatTarget;
        this.aktif = true;
    }

    public boolean evaluasiKondisi(EnvironmentCondition env) {
        if (!aktif) return false;

        if ("suhu".equalsIgnoreCase(parameter)) {
            double ambangSuhu = Double.parseDouble(nilaiAmbang);
            if (">".equals(operator)) return env.getSuhu() > ambangSuhu;
            if ("<".equals(operator)) return env.getSuhu() < ambangSuhu;
            if ("==".equals(operator)) return env.getSuhu() == ambangSuhu;
        } else if ("cahaya".equalsIgnoreCase(parameter)) {
            return env.getCahaya().equalsIgnoreCase(nilaiAmbang);
        } else if ("gerakan".equalsIgnoreCase(parameter)) {
            return env.isGerakan() == Boolean.parseBoolean(nilaiAmbang);
        }
        return false;
    }

    public void eksekusiAksi(boolean modeHematAktif) throws DeviceErrorException, InvalidInputException {
        if ("NYALAKAN".equalsIgnoreCase(aksi)) {
            perangkatTarget.nyalakan();
            if (modeHematAktif && perangkatTarget instanceof AirConditioner) {
                AirConditioner ac = (AirConditioner) perangkatTarget;
                if (ac.getSuhuTarget() < 25) {
                    ac.setSuhuTarget(25);
                }
            }
        } else if ("MATIKAN".equalsIgnoreCase(aksi)) {
            perangkatTarget.matikan();
        }
    }

    public String getNamaAturan() { return namaAturan; }
    public String getParameter() { return parameter; }
    public String getOperator() { return operator; }
    public String getNilaiAmbang() { return nilaiAmbang; }
    public String getAksi() { return aksi; }
    public Device getPerangkatTarget() { return perangkatTarget; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
