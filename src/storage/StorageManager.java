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
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;
import model.*;

public class StorageManager {
    private static final String FOLDER_DATA = "data";
    private static final String FILE_HOME = FOLDER_DATA + "/smarthome_data.json";
    private static final String FILE_ROOMS = FOLDER_DATA + "/rooms_devices.json";
    private static final String FILE_LOGS = FOLDER_DATA + "/rules_logs.json";

    public static void simpanData(SmartHome home) throws IOException {
        Files.createDirectories(Paths.get(FOLDER_DATA));

        try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(Paths.get(FILE_HOME), StandardCharsets.UTF_8))) {
            EnvironmentCondition env = home.getKondisiLingkungan();
            pw.println("{");
            pw.println("  \"namaRumah\": \"" + escapeJson(home.getNamaRumah()) + "\",");
            pw.printf(Locale.US, "  \"batasDaya\": %.1f,%n", home.getBatasDaya());
            pw.printf(Locale.US, "  \"tarifPerKwh\": %.2f,%n", home.getTarifPerKwh());
            pw.println("  \"modeHematAktif\": " + home.isModeHematAktif() + ",");
            pw.printf(Locale.US, "  \"suhu\": %.1f,%n", env.getSuhu());
            pw.println("  \"cahaya\": \"" + escapeJson(env.getCahaya()) + "\",");
            pw.println("  \"gerakan\": " + env.isGerakan());
            pw.println("}");
        }

        try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(Paths.get(FILE_ROOMS), StandardCharsets.UTF_8))) {
            pw.println("[");
            for (int i = 0; i < home.getDaftarRuangan().size(); i++) {
                Room room = home.getDaftarRuangan().get(i);
                pw.println("  {");
                pw.println("    \"namaRuangan\": \"" + escapeJson(room.getNamaRuangan()) + "\",");
                pw.println("    \"perangkat\": [");
                for (int j = 0; j < room.getDaftarPerangkat().size(); j++) {
                    Device d = room.getDaftarPerangkat().get(j);
                    String tipe = d.getClass().getSimpleName();
                    int nilaiKhusus = 0;
                    if (d instanceof Lamp) nilaiKhusus = ((Lamp) d).getKecerahan();
                    else if (d instanceof AirConditioner) nilaiKhusus = ((AirConditioner) d).getSuhuTarget();
                    else if (d instanceof Fan) nilaiKhusus = ((Fan) d).getKecepatan();
                    else if (d instanceof Television) nilaiKhusus = ((Television) d).getVolume();

                    StringBuilder jadwalStr = new StringBuilder();
                    for (int k = 0; k < d.getDaftarJadwal().size(); k++) {
                        Schedule s = d.getDaftarJadwal().get(k);
                        if (k > 0) jadwalStr.append(";");
                        jadwalStr.append(s.getHari()).append("|")
                                .append(s.getJamMulai()).append("|")
                                .append(s.getJamSelesai()).append("|")
                                .append(s.isAktif());
                    }

                    String komaDev = (j < room.getDaftarPerangkat().size() - 1) ? "," : "";
                    pw.printf(Locale.US,
                            "      {\"tipe\":\"%s\", \"nama\":\"%s\", \"daya\":%.1f, \"esensial\":%b, \"status\":%b, \"error\":%b, \"nilai\":%d, \"jadwal\":\"%s\"}%s%n",
                            escapeJson(tipe), escapeJson(d.getNamaPerangkat()), d.getDayaWatt(),
                            d.isEsensial(), d.isStatus(), d.isKondisiError(), nilaiKhusus,
                            escapeJson(jadwalStr.toString()), komaDev);
                }
                pw.println("    ]");
                String komaRoom = (i < home.getDaftarRuangan().size() - 1) ? "," : "";
                pw.println("  }" + komaRoom);
            }
            pw.println("]");
        }

        try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(Paths.get(FILE_LOGS), StandardCharsets.UTF_8))) {
            pw.println("{");
            pw.println("  \"rules\": [");
            for (int i = 0; i < home.getDaftarAturan().size(); i++) {
                AutomationRule r = home.getDaftarAturan().get(i);
                String targetNama = (r.getPerangkatTarget() != null) ? r.getPerangkatTarget().getNamaPerangkat() : "";
                String ruangTarget = cariNamaRuanganPerangkat(home, r.getPerangkatTarget());
                String koma = (i < home.getDaftarAturan().size() - 1) ? "," : "";
                pw.printf("    {\"nama\":\"%s\", \"parameter\":\"%s\", \"operator\":\"%s\", \"ambang\":\"%s\", \"aksi\":\"%s\", \"ruangan\":\"%s\", \"target\":\"%s\", \"aktif\":%b}%s%n",
                        escapeJson(r.getNamaAturan()), escapeJson(r.getParameter()), escapeJson(r.getOperator()),
                        escapeJson(r.getNilaiAmbang()), escapeJson(r.getAksi()), escapeJson(ruangTarget),
                        escapeJson(targetNama), r.isAktif(), koma);
            }
            pw.println("  ],");
            pw.println("  \"logs\": [");
            for (int i = 0; i < home.getRiwayatLog().size(); i++) {
                String teks = home.getRiwayatLog().get(i).formatLog();
                String koma = (i < home.getRiwayatLog().size() - 1) ? "," : "";
                pw.println("    \"" + escapeJson(teks) + "\"" + koma);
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
            String isiHome = new String(Files.readAllBytes(Paths.get(FILE_HOME)), StandardCharsets.UTF_8);
            String namaRumah = ambilNilaiString(isiHome, "namaRumah", "Rumah Pintar Saya");
            double batasDaya = parseDoubleAman(ambilNilaiAngka(isiHome, "batasDaya", "2200"), 2200.0);
            double tarif = parseDoubleAman(ambilNilaiAngka(isiHome, "tarifPerKwh", "1444.7"), 1444.7);
            boolean modeHemat = Boolean.parseBoolean(ambilNilaiAngka(isiHome, "modeHematAktif", "false"));
            double suhu = parseDoubleAman(ambilNilaiAngka(isiHome, "suhu", "27.0"), 27.0);
            String cahaya = ambilNilaiString(isiHome, "cahaya", "Terang");
            boolean gerakan = Boolean.parseBoolean(ambilNilaiAngka(isiHome, "gerakan", "false"));

            SmartHome home = new SmartHome(namaRumah, batasDaya, tarif);
            try {
                home.getKondisiLingkungan().ubahKondisi(suhu, cahaya, gerakan);
            } catch (Exception ignored) {}
            User admin = new User("Sistem", "Administrator");

            File fileRooms = new File(FILE_ROOMS);
            if (fileRooms.exists()) {
                Room currentRoom = null;
                for (String baris : Files.readAllLines(Paths.get(FILE_ROOMS), StandardCharsets.UTF_8)) {
                    baris = baris.trim();
                    try {
                        if (baris.startsWith("\"namaRuangan\"")) {
                            String namaRoom = ambilNilaiString(baris, "namaRuangan", "Ruangan");
                            currentRoom = new Room(namaRoom);
                            home.muatRuanganTanpaLog(currentRoom);
                        } else if (baris.startsWith("{\"tipe\"") && currentRoom != null) {
                            String tipe = ambilNilaiString(baris, "tipe", "Lamp");
                            String nama = ambilNilaiString(baris, "nama", "Perangkat");
                            double daya = parseDoubleAman(ambilNilaiAngka(baris, "daya", "10").replace(",", "."), 10.0);
                            boolean esensial = Boolean.parseBoolean(ambilNilaiAngka(baris, "esensial", "false"));
                            boolean status = Boolean.parseBoolean(ambilNilaiAngka(baris, "status", "false"));
                            boolean error = Boolean.parseBoolean(ambilNilaiAngka(baris, "error", "false"));
                            int nilai = parseIntAman(ambilNilaiAngka(baris, "nilai", "50"), 50);
                            String jadwalRaw = ambilNilaiString(baris, "jadwal", "");

                            Device dev = buatPerangkat(tipe, nama, daya, esensial, nilai);
                            if (status && !error) {
                                try { dev.nyalakan(); } catch (Exception ignored) {}
                            }
                            // Muat jadwal sebelum setKondisiError agar jadwal perangkat error tetap terbaca
                            if (!jadwalRaw.isEmpty()) {
                                for (String item : jadwalRaw.split(";")) {
                                    String[] p = item.split("\\|");
                                    if (p.length == 4) {
                                        try {
                                            Schedule s = new Schedule(p[0], LocalTime.parse(p[1]), LocalTime.parse(p[2]), Boolean.parseBoolean(p[3]));
                                            dev.tambahJadwal(s);
                                        } catch (Exception ignored) {}
                                    }
                                }
                            }
                            dev.setKondisiError(error);
                            currentRoom.tambahPerangkat(admin, dev);
                        }
                    } catch (Exception barisErr) {
                        // Lewati hanya baris yang rusak agar data lain tetap terselamatkan
                    }
                }
            }

            home.setModeHematTanpaLog(modeHemat);

            File fileLogs = new File(FILE_LOGS);
            if (fileLogs.exists()) {
                boolean sedangBacaLogs = false;
                for (String baris : Files.readAllLines(Paths.get(FILE_LOGS), StandardCharsets.UTF_8)) {
                    baris = baris.trim();
                    try {
                        if (baris.startsWith("{\"nama\"")) {
                            String nama = ambilNilaiString(baris, "nama", "Aturan");
                            String parameter = ambilNilaiString(baris, "parameter", "suhu");
                            String operator = ambilNilaiString(baris, "operator", ">");
                            String ambang = ambilNilaiString(baris, "ambang", "30");
                            String aksi = ambilNilaiString(baris, "aksi", "NYALAKAN");
                            String ruangTarget = ambilNilaiString(baris, "ruangan", "");
                            String targetNama = ambilNilaiString(baris, "target", "");
                            boolean aktif = Boolean.parseBoolean(ambilNilaiAngka(baris, "aktif", "true"));

                            Device targetDev = cariPerangkat(home, ruangTarget, targetNama);
                            if (targetDev != null) {
                                AutomationRule rule = new AutomationRule(nama, parameter, operator, ambang, aksi, targetDev);
                                rule.setAktif(aktif);
                                home.muatAturanTanpaLog(rule);
                            }
                        } else if (baris.startsWith("\"logs\"")) {
                            sedangBacaLogs = true;
                        } else if (sedangBacaLogs && baris.startsWith("]")) {
                            sedangBacaLogs = false;
                        } else if (sedangBacaLogs && baris.startsWith("\"")) {
                            String bersih = baris.endsWith(",") ? baris.substring(0, baris.length() - 1) : baris;
                            if (bersih.length() >= 2 && bersih.startsWith("\"") && bersih.endsWith("\"")) {
                                String isiLog = unescapeJson(bersih.substring(1, bersih.length() - 1));
                                int idxTutup = isiLog.indexOf("] ");
                                if (isiLog.startsWith("[") && idxTutup > 1) {
                                    String waktuStr = isiLog.substring(1, idxTutup);
                                    String pesanMurni = isiLog.substring(idxTutup + 2);
                                    try {
                                        LocalDateTime waktu = LocalDateTime.parse(waktuStr, ActivityLog.FORMATTER);
                                        home.tambahLogLangsung(new ActivityLog(waktu, pesanMurni));
                                    } catch (Exception ex) {
                                        home.tambahLogLangsung(new ActivityLog(pesanMurni));
                                    }
                                } else {
                                    home.tambahLogLangsung(new ActivityLog(isiLog));
                                }
                            }
                        }
                    } catch (Exception barisErr) {
                        // Lewati baris rusak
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

    private static String cariNamaRuanganPerangkat(SmartHome home, Device target) {
        if (target == null) return "";
        for (Room r : home.getDaftarRuangan()) {
            if (r.getDaftarPerangkat().contains(target)) {
                return r.getNamaRuangan();
            }
        }
        return "";
    }

    private static Device cariPerangkat(SmartHome home, String namaRuangan, String namaTarget) {
        if (namaRuangan != null && !namaRuangan.isEmpty()) {
            for (Room r : home.getDaftarRuangan()) {
                if (r.getNamaRuangan().equals(namaRuangan)) {
                    for (Device d : r.getDaftarPerangkat()) {
                        if (d.getNamaPerangkat().equals(namaTarget)) return d;
                    }
                }
            }
        }
        // Fallback untuk file JSON versi lama tanpa field "ruangan"
        for (Room r : home.getDaftarRuangan()) {
            for (Device d : r.getDaftarPerangkat()) {
                if (d.getNamaPerangkat().equals(namaTarget)) return d;
            }
        }
        return null;
    }

    private static Device buatPerangkat(String tipe, String nama, double daya, boolean esensial, int nilai) {
        switch (tipe) {
            case "AirConditioner": return new AirConditioner(nama, daya, esensial, Math.max(16, Math.min(30, nilai)));
            case "Fan": return new Fan(nama, daya, esensial, Math.max(1, Math.min(5, nilai)));
            case "Television": return new Television(nama, daya, esensial, Math.max(0, Math.min(100, nilai)));
            default: return new Lamp(nama, daya, esensial, Math.max(0, Math.min(100, nilai)));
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

            home.muatRuanganTanpaLog(ruangTamu);
            home.muatRuanganTanpaLog(kamarTidur);
            home.catatLog("Inisialisasi data default berhasil.");
        } catch (Exception ignored) {}
        return home;
    }

    private static double parseDoubleAman(String str, double def) {
        try {
            double v = Double.parseDouble(str);
            return (Double.isNaN(v) || Double.isInfinite(v)) ? def : v;
        } catch (Exception e) {
            return def;
        }
    }

    private static int parseIntAman(String str, int def) {
        try {
            return Integer.parseInt(str);
        } catch (Exception e) {
            return def;
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "")
                .replace("\n", "\\n");
    }

    private static String unescapeJson(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(i + 1);
                if (next == '"' || next == '\\') {
                    sb.append(next);
                    i++;
                    continue;
                } else if (next == 'n') {
                    sb.append('\n');
                    i++;
                    continue;
                }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String ambilNilaiString(String teks, String kunci, String defaultVal) {
        String cari = "\"" + kunci + "\":";
        int idx = teks.indexOf(cari);
        if (idx == -1) return defaultVal;
        int pos = idx + cari.length();
        while (pos < teks.length() && Character.isWhitespace(teks.charAt(pos))) pos++;
        if (pos >= teks.length() || teks.charAt(pos) != '"') return defaultVal;
        pos++;
        StringBuilder sb = new StringBuilder();
        while (pos < teks.length()) {
            char c = teks.charAt(pos);
            if (c == '\\' && pos + 1 < teks.length()) {
                char next = teks.charAt(pos + 1);
                if (next == '"' || next == '\\') {
                    sb.append(next);
                    pos += 2;
                    continue;
                } else if (next == 'n') {
                    sb.append('\n');
                    pos += 2;
                    continue;
                }
            }
            if (c == '"') return sb.toString();
            sb.append(c);
            pos++;
        }
        return defaultVal;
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