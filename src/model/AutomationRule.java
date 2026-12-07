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
        if (namaAturan == null || namaAturan.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama aturan tidak boleh kosong.");
        }
        if (parameter == null || operator == null || nilaiAmbang == null || aksi == null || perangkatTarget == null) {
            throw new IllegalArgumentException("Data aturan otomatisasi tidak lengkap.");
        }

        String param = parameter.trim().toLowerCase();
        String op = operator.trim();
        String nilai = nilaiAmbang.trim();
        String aksiUpper = aksi.trim().toUpperCase();

        if ("suhu".equals(param)) {
            if (!">".equals(op) && !"<".equals(op) && !"==".equals(op)) {
                throw new IllegalArgumentException("Operator suhu harus '>', '<', atau '=='.");
            }
            try {
                double val = Double.parseDouble(nilai);
                if (Double.isNaN(val) || Double.isInfinite(val) || val < -50 || val > 100) {
                    throw new IllegalArgumentException("Ambang suhu harus di antara -50 hingga 100°C.");
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Nilai ambang suhu harus berupa angka yang valid.");
            }
        } else if ("cahaya".equals(param)) {
            if (!"==".equals(op)) {
                throw new IllegalArgumentException("Parameter cahaya hanya mendukung operator '=='.");
            }
            if (!"Terang".equalsIgnoreCase(nilai) && !"Gelap".equalsIgnoreCase(nilai)) {
                throw new IllegalArgumentException("Nilai ambang cahaya harus 'Terang' atau 'Gelap'.");
            }
            nilai = "Terang".equalsIgnoreCase(nilai) ? "Terang" : "Gelap";
        } else if ("gerakan".equals(param)) {
            if (!"==".equals(op)) {
                throw new IllegalArgumentException("Parameter gerakan hanya mendukung operator '=='.");
            }
            if (!"true".equalsIgnoreCase(nilai) && !"false".equalsIgnoreCase(nilai)) {
                throw new IllegalArgumentException("Nilai ambang gerakan harus 'true' atau 'false'.");
            }
            nilai = "true".equalsIgnoreCase(nilai) ? "true" : "false";
        } else {
            throw new IllegalArgumentException("Parameter harus 'suhu', 'cahaya', atau 'gerakan'.");
        }

        if (!"NYALAKAN".equals(aksiUpper) && !"MATIKAN".equals(aksiUpper)) {
            throw new IllegalArgumentException("Aksi harus 'NYALAKAN' atau 'MATIKAN'.");
        }

        this.namaAturan = namaAturan.trim();
        this.parameter = param;
        this.operator = op;
        this.nilaiAmbang = nilai;
        this.aksi = aksiUpper;
        this.perangkatTarget = perangkatTarget;
        this.aktif = true;
    }

    public boolean evaluasiKondisi(EnvironmentCondition env) {
        if (!aktif || env == null) return false;

        try {
            if ("suhu".equalsIgnoreCase(parameter)) {
                double ambangSuhu = Double.parseDouble(nilaiAmbang);
                if (">".equals(operator)) return env.getSuhu() > ambangSuhu;
                if ("<".equals(operator)) return env.getSuhu() < ambangSuhu;
                if ("==".equals(operator)) return env.getSuhu() == ambangSuhu;
            } else if ("cahaya".equalsIgnoreCase(parameter)) {
                return env.getCahaya() != null && env.getCahaya().equalsIgnoreCase(nilaiAmbang);
            } else if ("gerakan".equalsIgnoreCase(parameter)) {
                return env.isGerakan() == Boolean.parseBoolean(nilaiAmbang);
            }
        } catch (NumberFormatException e) {
            return false;
        }
        return false;
    }

    public void eksekusiAksi(boolean modeHematAktif) throws DeviceErrorException, InvalidInputException {
        if ("NYALAKAN".equalsIgnoreCase(aksi)) {
            perangkatTarget.nyalakan();
            if (modeHematAktif && perangkatTarget instanceof AirConditioner) {
                perangkatTarget.terapkanModeHemat();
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
