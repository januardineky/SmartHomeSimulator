/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package storage;

/**
 *
 * @author Januardi Neky Putra
 */
import java.io.*;
import java.nio.file.*;
import model.*;

public class StorageManager {
    private static final String FOLDER_DATA = "data";
    private static final String FILE_HOME = FOLDER_DATA + "/smarthome_data.json";
    private static final String FILE_ROOMS = FOLDER_DATA + "/rooms_devices.json";
    private static final String FILE_LOGS = FOLDER_DATA + "/rules_logs.json";

    public static void simpanData(SmartHome home) throws IOException {
        Files.createDirectories(Paths.get(FOLDER_DATA));

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_HOME))) {
            EnvironmentCondition env = home.getKondisiLingkungan();
            pw.println("{");
            pw.println("  \"namaRumah\": \"" + home.getNamaRumah() + "\",");
            pw.println("  \"batasDaya\": " + home.getBatasDaya() + ",");
            pw.println("  \"tarifPerKwh\": " + home.getTarifPerKwh() + ",");
            pw.println("  \"modeHematAktif\": " + home.isModeHematAktif() + ",");
            pw.println("  \"suhu\": " + env.getSuhu() + ",");
            pw.println("  \"cahaya\": \"" + env.getCahaya() + "\",");
            pw.println("  \"gerakan\": " + env.isGerakan());
            pw.println("}");
        }

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_ROOMS))) {
            pw.println("[");
            for (int i = 0; i < home.getDaftarRuangan().size(); i++) {
                Room room = home.getDaftarRuangan().get(i);
                pw.println("  {");
                pw.println("    \"namaRuangan\": \"" + room.getNamaRuangan() + "\",");
                pw.println("    \"perangkat\": [");
                for (int j = 0; j < room.getDaftarPerangkat().size(); j++) {
                    Device d = room.getDaftarPerangkat().get(j);
                    String tipe = d.getClass().getSimpleName();
                    int nilaiKhusus = 0;
                    if (d instanceof Lamp) nilaiKhusus = ((Lamp) d).getKecerahan();
                    else if (d instanceof AirConditioner) nilaiKhusus = ((AirConditioner) d).getSuhuTarget();
                    else if (d instanceof Fan) nilaiKhusus = ((Fan) d).getKecepatan();
                    else if (d instanceof Television) nilaiKhusus = ((Television) d).getVolume();

                    String komaDev = (j < room.getDaftarPerangkat().size() - 1) ? "," : "";
                    pw.printf(java.util.Locale.US,
                     "      {\"tipe\":\"%s\", \"nama\":\"%s\", \"daya\":%.1f, \"esensial\":%b, \"status\":%b, \"error\":%b, \"nilai\":%d}%s%n",
                        tipe, d.getNamaPerangkat(), d.getDayaWatt(), d.isEsensial(), d.isStatus(), d.isKondisiError(), nilaiKhusus, komaDev);
                }
                pw.println("    ]");
                String komaRoom = (i < home.getDaftarRuangan().size() - 1) ? "," : "";
                pw.println("  }" + komaRoom);
            }
            pw.println("]");
        }

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_LOGS))) {
            pw.println("{");
            pw.println("  \"rules\": [");
            for (int i = 0; i < home.getDaftarAturan().size(); i++) {
                AutomationRule r = home.getDaftarAturan().get(i);
                String targetNama = (r.getPerangkatTarget() != null) ? r.getPerangkatTarget().getNamaPerangkat() : "";
                String koma = (i < home.getDaftarAturan().size() - 1) ? "," : "";
                pw.printf("    {\"nama\":\"%s\", \"parameter\":\"%s\", \"operator\":\"%s\", \"ambang\":\"%s\", \"aksi\":\"%s\", \"target\":\"%s\"}%s%n",
                        r.getNamaAturan(), r.getParameter(), r.getOperator(), r.getNilaiAmbang(), r.getAksi(), targetNama, koma);
            }
            pw.println("  ],");
            pw.println("  \"logs\": [");
            for (int i = 0; i < home.getRiwayatLog().size(); i++) {
                String teks = home.getRiwayatLog().get(i).formatLog().replace("\"", "'");
                String koma = (i < home.getRiwayatLog().size() - 1) ? "," : "";
                pw.println("    \"" + teks + "\"" + koma);
            }
            pw.println("  ]");
            pw.println("}");
        }
    }

    public static SmartHome muatData() {
        File fileHome = new File(FILE_HOME);
        if (!fileHome.exists()) {
            return buatDataDefault();
        }

        try {
            String isiHome = new String(Files.readAllBytes(Paths.get(FILE_HOME)));
            String namaRumah = ambilNilaiString(isiHome, "namaRumah", "Rumah Pintar Saya");
            double batasDaya = Double.parseDouble(ambilNilaiAngka(isiHome, "batasDaya", "2200"));
            double tarif = Double.parseDouble(ambilNilaiAngka(isiHome, "tarifPerKwh", "1444.7"));
            boolean modeHemat = Boolean.parseBoolean(ambilNilaiAngka(isiHome, "modeHematAktif", "false"));
            double suhu = Double.parseDouble(ambilNilaiAngka(isiHome, "suhu", "27.0"));
            String cahaya = ambilNilaiString(isiHome, "cahaya", "Terang");
            boolean gerakan = Boolean.parseBoolean(ambilNilaiAngka(isiHome, "gerakan", "false"));

            SmartHome home = new SmartHome(namaRumah, batasDaya, tarif);
            home.getKondisiLingkungan().ubahKondisi(suhu, cahaya, gerakan);
            User admin = new User("Sistem", "Administrator");

            File fileRooms = new File(FILE_ROOMS);
            if (fileRooms.exists()) {
                Room currentRoom = null;
                for (String baris : Files.readAllLines(Paths.get(FILE_ROOMS))) {
                    baris = baris.trim();
                    if (baris.startsWith("\"namaRuangan\"")) {
                        String namaRoom = ambilNilaiString(baris, "namaRuangan", "Ruangan");
                        currentRoom = new Room(namaRoom);
                        home.tambahRuangan(admin, currentRoom);
                    } else if (baris.startsWith("{\"tipe\"") && currentRoom != null) {
                        String tipe = ambilNilaiString(baris, "tipe", "Lamp");
                        String nama = ambilNilaiString(baris, "nama", "Perangkat");
                        double daya = Double.parseDouble(ambilNilaiAngka(baris, "daya", "10").replace(",", "."));
                        boolean esensial = Boolean.parseBoolean(ambilNilaiAngka(baris, "esensial", "false"));
                        boolean status = Boolean.parseBoolean(ambilNilaiAngka(baris, "status", "false"));
                        boolean error = Boolean.parseBoolean(ambilNilaiAngka(baris, "error", "false"));
                        int nilai = Integer.parseInt(ambilNilaiAngka(baris, "nilai", "50"));

                        Device dev = buatPerangkat(tipe, nama, daya, esensial, nilai);
                        if (status) {
                            try { dev.nyalakan(); } catch (Exception ignored) {}
                        }
                        dev.setKondisiError(error);
                        currentRoom.tambahPerangkat(admin, dev);
                    }
                }
            }

            if (modeHemat) {
                home.aktifkanModeHemat(true);
            }

            File fileLogs = new File(FILE_LOGS);
            if (fileLogs.exists()) {
                boolean sedangBacaLogs = false;
                for (String baris : Files.readAllLines(Paths.get(FILE_LOGS))) {
                    baris = baris.trim();
                    if (baris.startsWith("{\"nama\"")) {
                        String nama = ambilNilaiString(baris, "nama", "Aturan");
                        String parameter = ambilNilaiString(baris, "parameter", "suhu");
                        String operator = ambilNilaiString(baris, "operator", ">");
                        String ambang = ambilNilaiString(baris, "ambang", "30");
                        String aksi = ambilNilaiString(baris, "aksi", "NYALAKAN");
                        String targetNama = ambilNilaiString(baris, "target", "");

                        Device targetDev = cariPerangkatByNama(home, targetNama);
                        if (targetDev != null) {
                            home.tambahAturan(new AutomationRule(nama, parameter, operator, ambang, aksi, targetDev));
                        }
                    } else if (baris.startsWith("\"logs\"")) {
                        sedangBacaLogs = true;
                    } else if (sedangBacaLogs && baris.startsWith("]")) {
                        sedangBacaLogs = false;
                    } else if (sedangBacaLogs && baris.startsWith("\"")) {
                        String isiLog = baris.endsWith(",")
                                ? baris.substring(1, baris.length() - 2)
                                : baris.substring(1, baris.length() - 1);
                        int idxTutup = isiLog.indexOf("] ");
                        String pesanMurni = (idxTutup != -1) ? isiLog.substring(idxTutup + 2) : isiLog;
                        home.catatLog(pesanMurni);
                    }
                }
            }

            home.catatLog("Data berhasil dimuat dari penyimpanan lokal.");
            return home;
        } catch (Exception e) {
            e.printStackTrace();
            return buatDataDefault();
        }
    }

    private static Device cariPerangkatByNama(SmartHome home, String namaTarget) {
        for (Room r : home.getDaftarRuangan()) {
            for (Device d : r.getDaftarPerangkat()) {
                if (d.getNamaPerangkat().equals(namaTarget)) {
                    return d;
                }
            }
        }
        return null;
    }

    private static Device buatPerangkat(String tipe, String nama, double daya, boolean esensial, int nilai) {
        switch (tipe) {
            case "AirConditioner": return new AirConditioner(nama, daya, esensial, nilai);
            case "Fan": return new Fan(nama, daya, esensial, nilai);
            case "Television": return new Television(nama, daya, esensial, nilai);
            default: return new Lamp(nama, daya, esensial, nilai);
        }
    }

    private static SmartHome buatDataDefault() {
        SmartHome home = new SmartHome("Smart Home Simulator", 2200.0, 1444.7);
        User admin = new User("Admin", "Administrator");
        try {
            Room ruangTamu = new Room("Ruang Tamu");
            ruangTamu.tambahPerangkat(admin, new Lamp("Lampu Utama", 15, true, 80));
            ruangTamu.tambahPerangkat(admin, new AirConditioner("AC Ruang Tamu", 800, false, 22));
            ruangTamu.tambahPerangkat(admin, new Television("Smart TV", 120, false, 30));

            Room kamarTidur = new Room("Kamar Tidur");
            kamarTidur.tambahPerangkat(admin, new Lamp("Lampu Tidur", 10, false, 40));
            kamarTidur.tambahPerangkat(admin, new Fan("Kipas Angin", 45, false, 3));

            home.tambahRuangan(admin, ruangTamu);
            home.tambahRuangan(admin, kamarTidur);
            home.catatLog("Inisialisasi data default berhasil.");
        } catch (Exception ignored) {}
        return home;
    }

    private static String ambilNilaiString(String teks, String kunci, String defaultVal) {
        String cari = "\"" + kunci + "\":";
        int idx = teks.indexOf(cari);
        if (idx == -1) return defaultVal;
        int awal = teks.indexOf("\"", idx + cari.length()) + 1;
        int akhir = teks.indexOf("\"", awal);
        return (awal > 0 && akhir > awal) ? teks.substring(awal, akhir) : defaultVal;
    }

    private static String ambilNilaiAngka(String teks, String kunci, String defaultVal) {
        String cari = "\"" + kunci + "\":";
        int idx = teks.indexOf(cari);
        if (idx == -1) return defaultVal;
        int awal = idx + cari.length();
        while (awal < teks.length() && teks.charAt(awal) == ' ') awal++;
        int akhir = awal;
        while (akhir < teks.length() && ",}\r\n ".indexOf(teks.charAt(akhir)) == -1) akhir++;
        return teks.substring(awal, akhir).trim();
    }
}