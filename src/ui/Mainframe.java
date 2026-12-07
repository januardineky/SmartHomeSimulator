/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package ui;

import exception.DeviceErrorException;
import exception.InvalidInputException;
import exception.ScheduleConflictException;
import java.awt.Color;
import java.time.LocalTime;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import model.*;
import storage.StorageManager;

/**
 *
 * @author Januardi Neky Putra
 */
public class Mainframe extends javax.swing.JFrame {
    private SmartHome smartHome;
    private User currentUser;
    private DefaultTableModel modelPerangkat;
    private DefaultTableModel modelAturan;
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(Mainframe.class.getName());

    /**
     * Creates new form Mainframe
     */
    public Mainframe() {
        initComponents();
        setLocationRelativeTo(null);
        
        this.smartHome = StorageManager.muatData();
        this.currentUser = new User("Admin", "Administrator");
        
        modelPerangkat = new DefaultTableModel(
            new String[]{"Nama Perangkat", "Tipe", "Daya (W)", "Esensial", "Status", "Error", "Pengaturan"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblPerangkat.setModel(modelPerangkat);

        // Atur kolom tabel aturan
        modelAturan = new DefaultTableModel(
            new String[]{"Nama Aturan", "Kondisi", "Aksi", "Perangkat Target"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tblAturan.setModel(modelAturan);

        boolean modeHematAwal = smartHome.isModeHematAktif();
        btnModeHemat.setSelected(modeHematAwal);
        btnModeHemat.setText(modeHematAwal ? "Mode Hemat: ON" : "Mode Hemat: OFF");

        EnvironmentCondition envAwal = smartHome.getKondisiLingkungan();
        txtSuhu.setText(String.valueOf(envAwal.getSuhu()));
        cbCahaya.setSelectedItem(envAwal.getCahaya());
        chkGerakan.setSelected(envAwal.isGerakan());
        
        cekJadwalTerlewatSaatBuka();
        refreshSemuaTampilan();
        rapikanSemuaTombol(this);
        mulaiTimerJadwal();
        btnUbahRuangan.setEnabled(true);
    }
    
    private void cekJadwalTerlewatSaatBuka() {
        String[] namaHari = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};
        String hariSekarang = namaHari[java.time.LocalDate.now().getDayOfWeek().getValue() - 1];
        java.time.LocalTime jamSekarang = java.time.LocalTime.now();

        boolean adaPerubahan = false;
        StringBuilder daftarTerlewat = new StringBuilder();

        for (Room room : smartHome.getDaftarRuangan()) {
            for (Device dev : room.getDaftarPerangkat()) {
                for (Schedule s : dev.getDaftarJadwal()) {
                    if (!s.isAktif() || !s.getHari().equalsIgnoreCase(hariSekarang)) {
                        continue;
                    }

                    // Kasus 1: Jadwal hari ini sudah terlewat (jamSekarang >= jamSelesai)
                    if (!jamSekarang.isBefore(s.getJamSelesai())) {
                        String info = dev.getNamaPerangkat() + " (" + s.getHari() + " " + s.getJamMulai() + " - " + s.getJamSelesai() + ")";
                        smartHome.catatLog("Jadwal terlewat saat aplikasi ditutup: " + info);
                        daftarTerlewat.append("- ").append(info).append("\n");
                        s.setSedangBerjalanOlehJadwal(false);
                        adaPerubahan = true;
                    }
                    // Kasus 2: Aplikasi dibuka di tengah-tengah jadwal yang sedang berlangsung
                    else if (!jamSekarang.isBefore(s.getJamMulai()) && jamSekarang.isBefore(s.getJamSelesai())) {
                        try {
                            if (!dev.isStatus()) {
                                dev.nyalakan();
                                if (smartHome.isModeHematAktif() && dev instanceof AirConditioner) {
                                    dev.terapkanModeHemat();
                                }
                                smartHome.catatLog("Jadwal otomatis (saat buka): " + dev.getNamaPerangkat() + " dinyalakan (" + s.getJamMulai() + " - " + s.getJamSelesai() + ").");
                                adaPerubahan = true;
                            }
                            s.setSedangBerjalanOlehJadwal(true);
                        } catch (Exception ex) {
                            smartHome.catatLog("Gagal eksekusi jadwal pada " + dev.getNamaPerangkat() + ": " + ex.getMessage());
                            adaPerubahan = true;
                        }
                    }
                }
            }
        }

        if (adaPerubahan) {
            smartHome.tanganiOverloadDaya();
        }
    }
    
    private void mulaiTimerJadwal() {
        javax.swing.Timer timerJadwal = new javax.swing.Timer(5000, e -> {
            String[] namaHari = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};
            String hariSekarang = namaHari[java.time.LocalDate.now().getDayOfWeek().getValue() - 1];
            java.time.LocalTime jamSekarang = java.time.LocalTime.now();
            boolean adaPerubahan = false;

            for (Room room : smartHome.getDaftarRuangan()) {
                for (Device dev : room.getDaftarPerangkat()) {
                    for (Schedule s : dev.getDaftarJadwal()) {
                        if (!s.isAktif() || !s.getHari().equalsIgnoreCase(hariSekarang)) {
                            continue;
                        }
                        try {
                            boolean dalamRentang = !jamSekarang.isBefore(s.getJamMulai()) && jamSekarang.isBefore(s.getJamSelesai());
                            if (dalamRentang && !s.isSedangBerjalanOlehJadwal()) {
                                if (!dev.isStatus()) {
                                    dev.nyalakan();
                                    if (smartHome.isModeHematAktif() && dev instanceof AirConditioner) {
                                        dev.terapkanModeHemat();
                                    }
                                    smartHome.catatLog("Jadwal otomatis: " + dev.getNamaPerangkat() + " dinyalakan (" + s.getJamMulai() + " - " + s.getJamSelesai() + ").");
                                    adaPerubahan = true;
                                }
                                s.setSedangBerjalanOlehJadwal(true);
                            } else if (!dalamRentang && s.isSedangBerjalanOlehJadwal()) {
                                if (dev.isStatus()) {
                                    dev.matikan();
                                    smartHome.catatLog("Jadwal otomatis: " + dev.getNamaPerangkat() + " dimatikan (jadwal berakhir).");
                                    adaPerubahan = true;
                                }
                                s.setSedangBerjalanOlehJadwal(false);
                            }
                        } catch (Exception ex) {
                            smartHome.catatLog("Gagal eksekusi jadwal pada " + dev.getNamaPerangkat() + ": " + ex.getMessage());
                            adaPerubahan = true;
                        }
                    }
                }
            }

            if (adaPerubahan) {
                smartHome.tanganiOverloadDaya();
                refreshSemuaTampilan();
            }
        });
        timerJadwal.start();
    }
    
    private void rapikanSemuaTombol(java.awt.Container container) {
        for (java.awt.Component c : container.getComponents()) {
            if (c instanceof javax.swing.JComboBox || c instanceof javax.swing.JCheckBox) {
                continue;
            } else if (c instanceof javax.swing.AbstractButton) {
                javax.swing.AbstractButton btn = (javax.swing.AbstractButton) c;
                btn.setContentAreaFilled(false);
                btn.setOpaque(true);
                btn.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 16, 8, 16));
            }   else if (c instanceof java.awt.Container) {
                rapikanSemuaTombol((java.awt.Container) c);
            }
        }
        cbPeran.setPreferredSize(new java.awt.Dimension(140, 32));
        cbRuangan.setPreferredSize(new java.awt.Dimension(170, 34));
    }
    
    private void refreshSemuaTampilan() {
        String selected = (String) cbRuangan.getSelectedItem();
        cbRuangan.removeAllItems();
        for (Room r : smartHome.getDaftarRuangan()) {
            cbRuangan.addItem(r.getNamaRuangan());
        }
        if (selected != null) cbRuangan.setSelectedItem(selected);

        double totalDaya = smartHome.hitungTotalDayaAktif();
        lblDaya.setText(String.format("Daya Aktif: %.1f W / %.1f W", totalDaya, smartHome.getBatasDaya()));
        lblDaya.setForeground(smartHome.cekOverloadDaya() ? new Color(248, 113, 113) : new Color(56, 189, 248));

        refreshTabelPerangkat();
        refreshTabelAturan();
        refreshLog();
    }

    private void refreshTabelPerangkat() {
        modelPerangkat.setRowCount(0);
        Room room = getRuanganTerpilih();
        if (room == null) return;
        for (Device d : room.getDaftarPerangkat()) {
            modelPerangkat.addRow(new Object[]{
                d.getNamaPerangkat(),
                d.getClass().getSimpleName(),
                d.getDayaWatt(),
                d.isEsensial() ? "Ya" : "Tidak",
                d.isStatus() ? "ON" : "OFF",
                d.isKondisiError() ? "ERROR" : "Normal",
                d.getInfoPengaturan()
            });
        }
    }

    private void refreshTabelAturan() {
        modelAturan.setRowCount(0);
        for (AutomationRule r : smartHome.getDaftarAturan()) {
            modelAturan.addRow(new Object[]{
                r.getNamaAturan(),
                r.getParameter() + " " + r.getOperator() + " " + r.getNilaiAmbang(),
                r.getAksi(),
                r.getPerangkatTarget().getNamaPerangkat()
            });
        }
    }

    private void refreshLog() {
        StringBuilder sb = new StringBuilder();
        for (ActivityLog log : smartHome.getRiwayatLog()) {
            sb.append(log.formatLog()).append("\n");
        }
        txtLog.setText(sb.toString());
    }

    private Device getPerangkatTerpilih() {
        Room room = getRuanganTerpilih();
        int row = tblPerangkat.getSelectedRow();
        if (room == null || row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih perangkat pada tabel terlebih dahulu.");
            return null;
        }
        return room.getDaftarPerangkat().get(row);
    }
    
    private Room getRuanganTerpilih() {
        String nama = (String) cbRuangan.getSelectedItem();
        if (nama == null) return null;
        for (Room r : smartHome.getDaftarRuangan()) {
            if (r.getNamaRuangan().equals(nama)) return r;
        }
        return null;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panelHeader = new javax.swing.JPanel();
        lblJudul = new javax.swing.JLabel();
        cbPeran = new javax.swing.JComboBox<>();
        lblDaya = new javax.swing.JLabel();
        btnModeHemat = new javax.swing.JToggleButton();
        btnSimpan = new javax.swing.JButton();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();
        cbRuangan = new javax.swing.JComboBox<>();
        btnTambahRuang = new javax.swing.JButton();
        btnHapusRuang = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblPerangkat = new javax.swing.JTable();
        btnOnOff = new javax.swing.JButton();
        btnAtur = new javax.swing.JButton();
        btnError = new javax.swing.JButton();
        btnJadwal = new javax.swing.JButton();
        btnTambahDev = new javax.swing.JButton();
        btnHapusDev = new javax.swing.JButton();
        btnLihatJadwal = new javax.swing.JButton();
        btnHitungBiaya = new javax.swing.JButton();
        btnUbahRuangan = new javax.swing.JButton();
        btnUbahPerangkat = new javax.swing.JButton();
        jPanel2 = new javax.swing.JPanel();
        jPanel4 = new javax.swing.JPanel();
        txtSuhu = new javax.swing.JTextField();
        cbCahaya = new javax.swing.JComboBox<>();
        chkGerakan = new javax.swing.JCheckBox();
        btnJalankanAuto = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        tblAturan = new javax.swing.JTable();
        btnTambahAturan = new javax.swing.JButton();
        btnHapusAturan = new javax.swing.JButton();
        jPanel3 = new javax.swing.JPanel();
        jScrollPane3 = new javax.swing.JScrollPane();
        txtLog = new javax.swing.JTextArea();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setBackground(new java.awt.Color(241, 245, 249));
        setPreferredSize(new java.awt.Dimension(1024, 680));
        setSize(new java.awt.Dimension(1024, 680));

        panelHeader.setBackground(new java.awt.Color(15, 23, 42));
        panelHeader.setPreferredSize(new java.awt.Dimension(100, 78));

        lblJudul.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblJudul.setForeground(new java.awt.Color(255, 255, 255));
        lblJudul.setText("Smart Home");

        cbPeran.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cbPeran.setForeground(new java.awt.Color(15, 23, 42));
        cbPeran.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Administrator", "Anggota" }));
        cbPeran.addActionListener(this::cbPeranActionPerformed);

        lblDaya.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblDaya.setForeground(new java.awt.Color(56, 189, 248));
        lblDaya.setText("Daya Aktif: 0 W / 2200 W");

        btnModeHemat.setBackground(new java.awt.Color(245, 158, 11));
        btnModeHemat.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnModeHemat.setForeground(new java.awt.Color(255, 255, 255));
        btnModeHemat.setText("Mode Hemat: OFF");
        btnModeHemat.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnModeHemat.setBorderPainted(false);
        btnModeHemat.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnModeHemat.setFocusPainted(false);
        btnModeHemat.setOpaque(true);
        btnModeHemat.addActionListener(this::btnModeHematActionPerformed);

        btnSimpan.setBackground(new java.awt.Color(37, 99, 235));
        btnSimpan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnSimpan.setForeground(new java.awt.Color(255, 255, 255));
        btnSimpan.setText("Simpan Data");
        btnSimpan.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnSimpan.setBorderPainted(false);
        btnSimpan.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnSimpan.setFocusPainted(false);
        btnSimpan.setOpaque(true);
        btnSimpan.addActionListener(this::btnSimpanActionPerformed);

        javax.swing.GroupLayout panelHeaderLayout = new javax.swing.GroupLayout(panelHeader);
        panelHeader.setLayout(panelHeaderLayout);
        panelHeaderLayout.setHorizontalGroup(
            panelHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelHeaderLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblJudul)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cbPeran, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(lblDaya)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btnModeHemat)
                .addGap(18, 18, 18)
                .addComponent(btnSimpan)
                .addGap(21, 21, 21))
        );
        panelHeaderLayout.setVerticalGroup(
            panelHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelHeaderLayout.createSequentialGroup()
                .addGap(27, 27, 27)
                .addGroup(panelHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblJudul)
                    .addComponent(cbPeran, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblDaya)
                    .addComponent(btnModeHemat)
                    .addComponent(btnSimpan))
                .addContainerGap(19, Short.MAX_VALUE))
        );

        jTabbedPane1.setBackground(new java.awt.Color(248, 250, 252));
        jTabbedPane1.setForeground(new java.awt.Color(15, 23, 42));
        jTabbedPane1.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        jTabbedPane1.setOpaque(true);

        cbRuangan.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cbRuangan.addActionListener(this::cbRuanganActionPerformed);

        btnTambahRuang.setBackground(new java.awt.Color(37, 99, 235));
        btnTambahRuang.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnTambahRuang.setForeground(new java.awt.Color(255, 255, 255));
        btnTambahRuang.setText("Tambah Ruangan");
        btnTambahRuang.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnTambahRuang.setBorderPainted(false);
        btnTambahRuang.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnTambahRuang.setFocusPainted(false);
        btnTambahRuang.setOpaque(true);
        btnTambahRuang.addActionListener(this::btnTambahRuangActionPerformed);

        btnHapusRuang.setBackground(new java.awt.Color(239, 68, 68));
        btnHapusRuang.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnHapusRuang.setForeground(new java.awt.Color(255, 255, 255));
        btnHapusRuang.setText("Hapus Ruangan");
        btnHapusRuang.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnHapusRuang.setBorderPainted(false);
        btnHapusRuang.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnHapusRuang.setFocusPainted(false);
        btnHapusRuang.setOpaque(true);
        btnHapusRuang.addActionListener(this::btnHapusRuangActionPerformed);

        tblPerangkat.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblPerangkat.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        tblPerangkat.setGridColor(new java.awt.Color(226, 232, 240));
        tblPerangkat.setRowHeight(32);
        tblPerangkat.setSelectionBackground(new java.awt.Color(219, 234, 254));
        tblPerangkat.setSelectionForeground(new java.awt.Color(15, 23, 42));
        jScrollPane1.setViewportView(tblPerangkat);

        btnOnOff.setBackground(new java.awt.Color(16, 185, 129));
        btnOnOff.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnOnOff.setForeground(new java.awt.Color(255, 255, 255));
        btnOnOff.setText("Nyalakan / Matikan");
        btnOnOff.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnOnOff.setBorderPainted(false);
        btnOnOff.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnOnOff.setFocusPainted(false);
        btnOnOff.setOpaque(true);
        btnOnOff.addActionListener(this::btnOnOffActionPerformed);

        btnAtur.setBackground(new java.awt.Color(59, 130, 246));
        btnAtur.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnAtur.setForeground(new java.awt.Color(255, 255, 255));
        btnAtur.setText("Atur Nilai");
        btnAtur.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnAtur.setBorderPainted(false);
        btnAtur.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnAtur.setFocusPainted(false);
        btnAtur.setOpaque(true);
        btnAtur.addActionListener(this::btnAturActionPerformed);

        btnError.setBackground(new java.awt.Color(249, 115, 22));
        btnError.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnError.setForeground(new java.awt.Color(255, 255, 255));
        btnError.setText("Simulasi Error");
        btnError.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnError.setBorderPainted(false);
        btnError.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnError.setFocusPainted(false);
        btnError.setOpaque(true);
        btnError.addActionListener(this::btnErrorActionPerformed);

        btnJadwal.setBackground(new java.awt.Color(99, 102, 241));
        btnJadwal.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnJadwal.setForeground(new java.awt.Color(255, 255, 255));
        btnJadwal.setText("Tambah Jadwal");
        btnJadwal.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnJadwal.setBorderPainted(false);
        btnJadwal.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnJadwal.setFocusPainted(false);
        btnJadwal.setOpaque(true);
        btnJadwal.addActionListener(this::btnJadwalActionPerformed);

        btnTambahDev.setBackground(new java.awt.Color(37, 99, 235));
        btnTambahDev.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnTambahDev.setForeground(new java.awt.Color(255, 255, 255));
        btnTambahDev.setText("Tambah Perangkat");
        btnTambahDev.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnTambahDev.setBorderPainted(false);
        btnTambahDev.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnTambahDev.setFocusPainted(false);
        btnTambahDev.setOpaque(true);
        btnTambahDev.addActionListener(this::btnTambahDevActionPerformed);

        btnHapusDev.setBackground(new java.awt.Color(239, 68, 68));
        btnHapusDev.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnHapusDev.setForeground(new java.awt.Color(255, 255, 255));
        btnHapusDev.setText("Hapus Perangkat");
        btnHapusDev.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnHapusDev.setBorderPainted(false);
        btnHapusDev.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnHapusDev.setFocusPainted(false);
        btnHapusDev.setOpaque(true);
        btnHapusDev.addActionListener(this::btnHapusDevActionPerformed);

        btnLihatJadwal.setBackground(new java.awt.Color(239, 68, 68));
        btnLihatJadwal.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnLihatJadwal.setForeground(new java.awt.Color(255, 255, 255));
        btnLihatJadwal.setText("Lihat / Hapus Jadwal");
        btnLihatJadwal.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnLihatJadwal.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnLihatJadwal.setOpaque(true);
        btnLihatJadwal.addActionListener(this::btnLihatJadwalActionPerformed);

        btnHitungBiaya.setBackground(new java.awt.Color(0, 153, 102));
        btnHitungBiaya.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnHitungBiaya.setForeground(new java.awt.Color(255, 255, 255));
        btnHitungBiaya.setText("Estimasi Biaya");
        btnHitungBiaya.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnHitungBiaya.setBorderPainted(false);
        btnHitungBiaya.setOpaque(true);
        btnHitungBiaya.addActionListener(this::btnHitungBiayaActionPerformed);

        btnUbahRuangan.setBackground(new java.awt.Color(37, 99, 235));
        btnUbahRuangan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnUbahRuangan.setForeground(new java.awt.Color(255, 255, 255));
        btnUbahRuangan.setText("Ubah Ruangan");
        btnUbahRuangan.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnUbahRuangan.setBorderPainted(false);
        btnUbahRuangan.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnUbahRuangan.setOpaque(true);
        btnUbahRuangan.addActionListener(this::btnUbahRuanganActionPerformed);

        btnUbahPerangkat.setBackground(new java.awt.Color(37, 99, 235));
        btnUbahPerangkat.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnUbahPerangkat.setForeground(new java.awt.Color(255, 255, 255));
        btnUbahPerangkat.setText("Ubah Perangkat");
        btnUbahPerangkat.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnUbahPerangkat.setBorderPainted(false);
        btnUbahPerangkat.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnUbahPerangkat.setOpaque(true);
        btnUbahPerangkat.addActionListener(this::btnUbahPerangkatActionPerformed);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(cbRuangan, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(btnTambahRuang)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(btnHapusRuang)
                                .addGap(18, 18, 18)
                                .addComponent(btnUbahRuangan))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(btnOnOff)
                                .addGap(18, 18, 18)
                                .addComponent(btnTambahDev)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnUbahPerangkat)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnHapusDev)
                                .addGap(18, 18, 18)
                                .addComponent(btnAtur)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(btnError)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(btnJadwal)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnLihatJadwal)
                                .addGap(30, 30, 30)
                                .addComponent(btnHitungBiaya)))
                        .addGap(0, 353, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnTambahRuang, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(cbRuangan, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnHapusRuang)
                        .addComponent(btnUbahRuangan)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 410, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnOnOff)
                    .addComponent(btnAtur)
                    .addComponent(btnError)
                    .addComponent(btnJadwal)
                    .addComponent(btnTambahDev)
                    .addComponent(btnHapusDev)
                    .addComponent(btnLihatJadwal)
                    .addComponent(btnHitungBiaya)
                    .addComponent(btnUbahPerangkat))
                .addContainerGap())
        );

        jTabbedPane1.addTab("Ruangan & Perangkat", jPanel1);

        jPanel4.setBackground(new java.awt.Color(255, 255, 255));
        jPanel4.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(203, 213, 225)));

        txtSuhu.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtSuhu.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        txtSuhu.setText("27");

        cbCahaya.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cbCahaya.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Terang", "Gelap" }));

        chkGerakan.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        chkGerakan.setForeground(new java.awt.Color(15, 23, 42));
        chkGerakan.setText("Ada Gerakan");

        btnJalankanAuto.setBackground(new java.awt.Color(16, 185, 129));
        btnJalankanAuto.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnJalankanAuto.setForeground(new java.awt.Color(255, 255, 255));
        btnJalankanAuto.setText("Jalankan Otomatisasi");
        btnJalankanAuto.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnJalankanAuto.setBorderPainted(false);
        btnJalankanAuto.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnJalankanAuto.setFocusPainted(false);
        btnJalankanAuto.setOpaque(true);
        btnJalankanAuto.addActionListener(this::btnJalankanAutoActionPerformed);

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGap(35, 35, 35)
                .addComponent(txtSuhu, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(cbCahaya, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(chkGerakan)
                .addGap(18, 18, 18)
                .addComponent(btnJalankanAuto)
                .addContainerGap(1033, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cbCahaya, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkGerakan)
                    .addComponent(btnJalankanAuto)
                    .addComponent(txtSuhu, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(21, Short.MAX_VALUE))
        );

        tblAturan.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane2.setViewportView(tblAturan);

        btnTambahAturan.setBackground(new java.awt.Color(37, 99, 235));
        btnTambahAturan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnTambahAturan.setForeground(new java.awt.Color(255, 255, 255));
        btnTambahAturan.setText("Tambah Aturan");
        btnTambahAturan.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnTambahAturan.setBorderPainted(false);
        btnTambahAturan.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btnTambahAturan.setFocusPainted(false);
        btnTambahAturan.setOpaque(true);
        btnTambahAturan.addActionListener(this::btnTambahAturanActionPerformed);

        btnHapusAturan.setBackground(new java.awt.Color(239, 68, 68));
        btnHapusAturan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnHapusAturan.setForeground(new java.awt.Color(255, 255, 255));
        btnHapusAturan.setText("Hapus Aturan");
        btnHapusAturan.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btnHapusAturan.setBorderPainted(false);
        btnHapusAturan.setOpaque(true);
        btnHapusAturan.addActionListener(this::btnHapusAturanActionPerformed);

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jScrollPane2)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnHapusAturan)
                        .addGap(31, 31, 31)
                        .addComponent(btnTambahAturan)))
                .addContainerGap())
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 376, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnTambahAturan)
                    .addComponent(btnHapusAturan))
                .addContainerGap())
        );

        jTabbedPane1.addTab("Otomatisasi & Lingkungan", jPanel2);

        txtLog.setEditable(false);
        txtLog.setBackground(new java.awt.Color(15, 23, 42));
        txtLog.setColumns(20);
        txtLog.setFont(new java.awt.Font("Consolas", 0, 13)); // NOI18N
        txtLog.setForeground(new java.awt.Color(226, 232, 240));
        txtLog.setRows(5);
        txtLog.setMargin(new java.awt.Insets(10, 10, 10, 10));
        jScrollPane3.setViewportView(txtLog);

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 1518, Short.MAX_VALUE)
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane3, javax.swing.GroupLayout.DEFAULT_SIZE, 504, Short.MAX_VALUE))
        );

        jTabbedPane1.addTab("Riwayat Log", jPanel3);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(panelHeader, javax.swing.GroupLayout.DEFAULT_SIZE, 1518, Short.MAX_VALUE)
                    .addComponent(jTabbedPane1))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(panelHeader, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jTabbedPane1)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cbPeranActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbPeranActionPerformed
        String peran = (String) cbPeran.getSelectedItem();
        currentUser = new User("User", peran);
        smartHome.catatLog("Peran aktif diubah menjadi: " + peran);
        refreshLog();        // TODO add your handling code here:
    }//GEN-LAST:event_cbPeranActionPerformed

    private void btnModeHematActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnModeHematActionPerformed
        boolean aktif = btnModeHemat.isSelected();
        smartHome.aktifkanModeHemat(aktif);
        btnModeHemat.setText(aktif ? "Mode Hemat: ON" : "Mode Hemat: OFF");
        refreshSemuaTampilan();        // TODO add your handling code here:
    }//GEN-LAST:event_btnModeHematActionPerformed

    private void btnSimpanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSimpanActionPerformed
        try {
            StorageManager.simpanData(smartHome);
            JOptionPane.showMessageDialog(this, "Data berhasil disimpan ke folder data/!");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnSimpanActionPerformed

    private void cbRuanganActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbRuanganActionPerformed
        refreshTabelPerangkat();        // TODO add your handling code here:
    }//GEN-LAST:event_cbRuanganActionPerformed

    private void btnTambahRuangActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTambahRuangActionPerformed
        if (!currentUser.isAdministrator()) {
            JOptionPane.showMessageDialog(this, "Hanya Administrator yang dapat menambah ruangan.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String nama = JOptionPane.showInputDialog(this, "Nama ruangan baru:");
        if (nama == null) return;
        if (nama.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama ruangan tidak boleh kosong.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            smartHome.tambahRuangan(currentUser, new Room(nama.trim()));
            refreshSemuaTampilan();
            cbRuangan.setSelectedItem(nama.trim());
        } catch (InvalidInputException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Menambah Ruangan", JOptionPane.WARNING_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnTambahRuangActionPerformed

    private void btnHapusRuangActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHapusRuangActionPerformed
        Room room = getRuanganTerpilih();
        if (room == null) return;
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Yakin ingin menghapus ruangan '" + room.getNamaRuangan() + "' beserta semua perangkatnya?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION
        );
        if (konfirmasi != JOptionPane.YES_OPTION) return;
        try {
            smartHome.hapusRuangan(currentUser, room);
            refreshSemuaTampilan();
        } catch (InvalidInputException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Menghapus", JOptionPane.WARNING_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnHapusRuangActionPerformed

    private void btnOnOffActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOnOffActionPerformed
        Device dev = getPerangkatTerpilih();
        if (dev == null) return;
        try {
            if (dev.isStatus()) {
                dev.matikan();
                smartHome.catatLog(dev.getNamaPerangkat() + " dimatikan.");
            } else {
                dev.nyalakan();
                smartHome.catatLog(dev.getNamaPerangkat() + " dinyalakan.");
                smartHome.tanganiOverloadDaya();
            }
            refreshSemuaTampilan();
        } catch (DeviceErrorException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Perangkat Error", JOptionPane.ERROR_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnOnOffActionPerformed

    private void btnAturActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAturActionPerformed
        Device dev = getPerangkatTerpilih();
        if (dev == null) return;
        String input = JOptionPane.showInputDialog(this, "Masukkan nilai baru (" + dev.getInfoPengaturan() + "):");
        if (input == null) return;
        try {
            int nilai = Integer.parseInt(input.trim());
            if (dev instanceof Lamp) ((Lamp) dev).setKecerahan(nilai);
            else if (dev instanceof AirConditioner) ((AirConditioner) dev).setSuhuTarget(nilai);
            else if (dev instanceof Fan) ((Fan) dev).setKecepatan(nilai);
            else if (dev instanceof Television) ((Television) dev).setVolume(nilai);
            smartHome.catatLog("Pengaturan " + dev.getNamaPerangkat() + " diubah: " + dev.getInfoPengaturan());
            refreshSemuaTampilan();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Input harus berupa bilangan bulat yang valid!", "Format Salah", JOptionPane.ERROR_MESSAGE);
        } catch (DeviceErrorException | InvalidInputException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Mengatur", JOptionPane.ERROR_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnAturActionPerformed

    private void btnErrorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnErrorActionPerformed
        Device dev = getPerangkatTerpilih();
        if (dev == null) return;
        dev.setKondisiError(!dev.isKondisiError());
        smartHome.catatLog("Status error " + dev.getNamaPerangkat() + " diubah menjadi: " + dev.isKondisiError());
        refreshSemuaTampilan();        // TODO add your handling code here:
    }//GEN-LAST:event_btnErrorActionPerformed

    private void btnJadwalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnJadwalActionPerformed
        Device dev = getPerangkatTerpilih();
        if (dev == null) return;
        if (dev.isKondisiError()) {
            JOptionPane.showMessageDialog(this, "Perangkat " + dev.getNamaPerangkat() + " sedang dalam kondisi ERROR dan tidak tersedia!", "Perangkat Error (BR-01)", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String[] daftarHari = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};
        String hari = (String) JOptionPane.showInputDialog(this, "Pilih Hari:", "Hari Jadwal",
                JOptionPane.QUESTION_MESSAGE, null, daftarHari, daftarHari[0]);
        if (hari == null) return;

        String mulai = JOptionPane.showInputDialog(this, "Jam Mulai (HH:mm):", "18:00");
        if (mulai == null) return;
        String selesai = JOptionPane.showInputDialog(this, "Jam Selesai (HH:mm):", "22:00");
        if (selesai == null) return;

        try {
            Schedule s = new Schedule(hari, LocalTime.parse(mulai.trim()), LocalTime.parse(selesai.trim()), true);
            dev.tambahJadwal(s);
            smartHome.catatLog("Jadwal ditambahkan pada " + dev.getNamaPerangkat() + " (" + hari + " " + s.getJamMulai() + "-" + s.getJamSelesai() + ")");
            refreshLog();
            JOptionPane.showMessageDialog(this, "Jadwal berhasil ditambahkan!");
        } catch (ScheduleConflictException | InvalidInputException | DeviceErrorException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Jadwal Gagal", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Format jam salah! Gunakan format HH:mm (contoh: 08:30).", "Error", JOptionPane.ERROR_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnJadwalActionPerformed

    private void btnTambahDevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTambahDevActionPerformed
        if (!currentUser.isAdministrator()) {
            JOptionPane.showMessageDialog(this, "Hanya Administrator yang dapat menambah perangkat.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Room room = getRuanganTerpilih();
        if (room == null) {
            JOptionPane.showMessageDialog(this, "Buat atau pilih ruangan terlebih dahulu.");
            return;
        }
        String[] tipeList = {"Lamp", "AirConditioner", "Fan", "Television"};
        String tipe = (String) JOptionPane.showInputDialog(this, "Pilih tipe perangkat:", "Tambah Perangkat",
                JOptionPane.QUESTION_MESSAGE, null, tipeList, tipeList[0]);
        if (tipe == null) return;

        String nama = JOptionPane.showInputDialog(this, "Nama perangkat:");
        if (nama == null) return;
        if (nama.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama perangkat tidak boleh kosong.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String dayaStr = JOptionPane.showInputDialog(this, "Daya (Watt):", "50");
        if (dayaStr == null) return;

        try {
            double daya = Double.parseDouble(dayaStr.trim());
            if (Double.isNaN(daya) || Double.isInfinite(daya) || daya <= 0) {
                JOptionPane.showMessageDialog(this, "Daya watt harus angka valid lebih dari 0.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int esensialOpt = JOptionPane.showConfirmDialog(this, "Apakah perangkat ini esensial?", "Esensial", JOptionPane.YES_NO_OPTION);
            if (esensialOpt == JOptionPane.CLOSED_OPTION) return;

            boolean esensial = (esensialOpt == JOptionPane.YES_OPTION);
            Device dev;
            switch (tipe) {
                case "AirConditioner": dev = new AirConditioner(nama.trim(), daya, esensial, 24); break;
                case "Fan": dev = new Fan(nama.trim(), daya, esensial, 2); break;
                case "Television": dev = new Television(nama.trim(), daya, esensial, 25); break;
                default: dev = new Lamp(nama.trim(), daya, esensial, 80); break;
            }
            room.tambahPerangkat(currentUser, dev);
            smartHome.catatLog("Perangkat " + dev.getNamaPerangkat() + " ditambahkan ke " + room.getNamaRuangan());
            refreshSemuaTampilan();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Daya watt harus berupa angka yang valid!", "Format Salah", JOptionPane.ERROR_MESSAGE);
        } catch (InvalidInputException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal", JOptionPane.WARNING_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnTambahDevActionPerformed

    private void btnHapusDevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHapusDevActionPerformed
        Room room = getRuanganTerpilih();
        Device dev = getPerangkatTerpilih();
        if (room == null || dev == null) return;
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Yakin ingin menghapus perangkat '" + dev.getNamaPerangkat() + "'?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION
        );
        if (konfirmasi != JOptionPane.YES_OPTION) return;
        try {
            room.hapusPerangkat(currentUser, dev);
            smartHome.hapusAturanUntukPerangkat(dev);
            smartHome.catatLog("Perangkat " + dev.getNamaPerangkat() + " dihapus dari " + room.getNamaRuangan());
            refreshSemuaTampilan();
        } catch (InvalidInputException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Menghapus", JOptionPane.WARNING_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnHapusDevActionPerformed

    private void btnJalankanAutoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnJalankanAutoActionPerformed
        try {
            double suhu = Double.parseDouble(txtSuhu.getText().trim());
            String cahaya = (String) cbCahaya.getSelectedItem();
            boolean gerakan = chkGerakan.isSelected();
            smartHome.getKondisiLingkungan().ubahKondisi(suhu, cahaya, gerakan);
            smartHome.jalankanOtomatisasi();
            refreshSemuaTampilan();
            JOptionPane.showMessageDialog(this, "Kondisi lingkungan diperbarui & otomatisasi dieksekusi.");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Masukkan angka suhu yang valid!", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnJalankanAutoActionPerformed

    private void btnTambahAturanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTambahAturanActionPerformed
        if (!currentUser.isAdministrator()) {
            JOptionPane.showMessageDialog(this, "Hanya Administrator yang dapat menambah aturan otomatisasi.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Room room = getRuanganTerpilih();
        if (room == null || room.getDaftarPerangkat().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Pastikan ruangan terpilih memiliki minimal 1 perangkat.");
            return;
        }
        Device[] daftarDev = room.getDaftarPerangkat().toArray(new Device[0]);
        Device target = (Device) JOptionPane.showInputDialog(this, "Pilih Perangkat Target:", "Perangkat Target",
                JOptionPane.QUESTION_MESSAGE, null, daftarDev, daftarDev[0]);
        if (target == null) return;

        String nama = JOptionPane.showInputDialog(this, "Nama aturan:", "Auto Suhu Panas");
        if (nama == null) return;
        if (nama.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama aturan tidak boleh kosong.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String param = (String) JOptionPane.showInputDialog(this, "Parameter:", "Parameter",
                JOptionPane.QUESTION_MESSAGE, null, new String[]{"suhu", "cahaya", "gerakan"}, "suhu");
        if (param == null) return;

        String op;
        String nilai;
        if ("suhu".equals(param)) {
            op = (String) JOptionPane.showInputDialog(this, "Operator:", "Operator",
                    JOptionPane.QUESTION_MESSAGE, null, new String[]{">", "<", "=="}, ">");
            if (op == null) return;
            nilai = JOptionPane.showInputDialog(this, "Nilai ambang suhu (-50 s.d. 100°C):", "30");
            if (nilai == null) return;
        } else if ("cahaya".equals(param)) {
            op = "==";
            nilai = (String) JOptionPane.showInputDialog(this, "Kondisi cahaya:", "Nilai Ambang",
                    JOptionPane.QUESTION_MESSAGE, null, new String[]{"Gelap", "Terang"}, "Gelap");
            if (nilai == null) return;
        } else {
            op = "==";
            nilai = (String) JOptionPane.showInputDialog(this, "Ada gerakan?", "Nilai Ambang",
                    JOptionPane.QUESTION_MESSAGE, null, new String[]{"true", "false"}, "true");
            if (nilai == null) return;
        }

        String aksi = (String) JOptionPane.showInputDialog(this, "Aksi:", "Aksi",
                JOptionPane.QUESTION_MESSAGE, null, new String[]{"NYALAKAN", "MATIKAN"}, "NYALAKAN");
        if (aksi == null) return;

        try {
            AutomationRule rule = new AutomationRule(nama.trim(), param, op, nilai.trim(), aksi, target);
            smartHome.tambahAturan(currentUser, rule);
            refreshSemuaTampilan();
        } catch (InvalidInputException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Aturan Tidak Valid", JOptionPane.WARNING_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnTambahAturanActionPerformed

    private void btnHapusAturanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHapusAturanActionPerformed
        if (!"Administrator".equals(cbPeran.getSelectedItem())) {
            JOptionPane.showMessageDialog(this, "Hanya Administrator yang dapat menghapus aturan.", "Akses Ditolak", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int row = tblAturan.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih aturan pada tabel terlebih dahulu.", "Info", JOptionPane.WARNING_MESSAGE);
            return;
        }
        AutomationRule rule = smartHome.getDaftarAturan().get(row);
        smartHome.getDaftarAturan().remove(row);
        smartHome.catatLog("Aturan '" + rule.getNamaAturan() + "' dihapus.");
        refreshSemuaTampilan();// TODO add your handling code here:
    }//GEN-LAST:event_btnHapusAturanActionPerformed

    private void btnLihatJadwalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLihatJadwalActionPerformed
        Device dev = getPerangkatTerpilih();
        if (dev == null) return;

        java.util.List<Schedule> daftar = dev.getDaftarJadwal();
        if (daftar.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Perangkat " + dev.getNamaPerangkat() + " belum memiliki jadwal.", "Daftar Jadwal", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String[] pilihanJadwal = new String[daftar.size()];
        for (int i = 0; i < daftar.size(); i++) {
            Schedule s = daftar.get(i);
            pilihanJadwal[i] = (i + 1) + ". " + s.getHari() + " (" + s.getJamMulai() + " - " + s.getJamSelesai() + ")";
        }

        String terpilih = (String) JOptionPane.showInputDialog(
                this,
                "Daftar Jadwal " + dev.getNamaPerangkat() + ":\nPilih jadwal di bawah lalu klik OK untuk menghapusnya (atau Cancel untuk menutup):",
                "Daftar & Hapus Jadwal",
                JOptionPane.PLAIN_MESSAGE,
                null,
                pilihanJadwal,
                pilihanJadwal[0]
        );

        if (terpilih != null) {
            int indeks = Integer.parseInt(terpilih.split("\\.")[0]) - 1;
            Schedule jadwalDihapus = daftar.get(indeks);
            dev.getDaftarJadwal().remove(jadwalDihapus);
            smartHome.catatLog("Jadwal dihapus dari " + dev.getNamaPerangkat() + ": " + jadwalDihapus.getHari() + " " + jadwalDihapus.getJamMulai() + "-" + jadwalDihapus.getJamSelesai());
            refreshSemuaTampilan();
            JOptionPane.showMessageDialog(this, "Jadwal berhasil dihapus.");
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnLihatJadwalActionPerformed

    private void btnHitungBiayaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHitungBiayaActionPerformed
        String inputDurasi = JOptionPane.showInputDialog(this, "Masukkan simulasi durasi pemakaian (jam):", "2");
        if (inputDurasi == null || inputDurasi.trim().isEmpty()) return;

        try {
            double durasi = Double.parseDouble(inputDurasi.trim());
            if (Double.isNaN(durasi) || Double.isInfinite(durasi) || durasi <= 0) {
                JOptionPane.showMessageDialog(this, "Durasi harus angka valid lebih dari 0 jam.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
                return;
            }

            double tarif = smartHome.getTarifPerKwh();
            double totalWattAktif = 0;
            StringBuilder rincianPerangkat = new StringBuilder();

            for (Room room : smartHome.getDaftarRuangan()) {
                for (Device dev : room.getDaftarPerangkat()) {
                    if (dev.isStatus()) {
                        dev.catatEnergi(durasi, tarif);
                        double kwhDev = (dev.getDayaWatt() * durasi) / 1000.0;
                        double biayaDev = kwhDev * tarif;
                        totalWattAktif += dev.getDayaWatt();
                        rincianPerangkat.append(String.format("- %s (%s): %.2f kWh | Rp%,.2f\n",
                                dev.getNamaPerangkat(), room.getNamaRuangan(), kwhDev, biayaDev));
                    }
                }
            }

            if (totalWattAktif == 0) {
                JOptionPane.showMessageDialog(this, "Tidak ada perangkat yang sedang menyala (ON) untuk dihitung.", "Estimasi Biaya", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            double totalKwh = (totalWattAktif * durasi) / 1000.0;
            double totalBiaya = totalKwh * tarif;

            String pesan = String.format(
                    "Simulasi Pemakaian Selama %.1f Jam (Tarif: Rp%,.2f/kWh)\n\n"
                    + "Rincian Perangkat Menyala:\n%s\n"
                    + "Total Daya Aktif : %.1f Watt\n"
                    + "Total Konsumsi   : %.2f kWh\n"
                    + "Estimasi Biaya   : Rp%,.2f",
                    durasi, tarif, rincianPerangkat.toString(), totalWattAktif, totalKwh, totalBiaya
            );

            smartHome.catatLog(String.format("Perhitungan energi (%.1f jam): %.2f kWh, estimasi biaya Rp%,.2f", durasi, totalKwh, totalBiaya));
            refreshSemuaTampilan();
            JOptionPane.showMessageDialog(this, pesan, "Estimasi Konsumsi Energi & Biaya", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Masukkan angka yang valid untuk durasi jam.", "Format Salah", JOptionPane.ERROR_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnHitungBiayaActionPerformed

    private void btnUbahRuanganActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUbahRuanganActionPerformed
        if (!currentUser.isAdministrator()) {
            JOptionPane.showMessageDialog(this, "Hanya Administrator yang dapat mengubah ruangan.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Room room = getRuanganTerpilih();
        if (room == null) return;

        String namaBaru = JOptionPane.showInputDialog(this, "Nama Ruangan Baru:", room.getNamaRuangan());
        if (namaBaru == null) return;
        try {
            smartHome.ubahNamaRuangan(currentUser, room, namaBaru);
            refreshSemuaTampilan();
            cbRuangan.setSelectedItem(room.getNamaRuangan());
        } catch (InvalidInputException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Mengubah Ruangan", JOptionPane.WARNING_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnUbahRuanganActionPerformed

    private void btnUbahPerangkatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUbahPerangkatActionPerformed
        if (!currentUser.isAdministrator()) {
            JOptionPane.showMessageDialog(this, "Hanya Administrator yang dapat mengubah perangkat.", "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Room room = getRuanganTerpilih();
        Device dev = getPerangkatTerpilih();
        if (room == null || dev == null) return;

        String namaBaru = JOptionPane.showInputDialog(this, "Nama Perangkat Baru:", dev.getNamaPerangkat());
        if (namaBaru == null) return;
        if (namaBaru.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama perangkat tidak boleh kosong.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }
        for (Device d : room.getDaftarPerangkat()) {
            if (d != dev && d.getNamaPerangkat().equalsIgnoreCase(namaBaru.trim())) {
                JOptionPane.showMessageDialog(this, "Perangkat dengan nama tersebut sudah ada di ruangan ini.", "Duplikat", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        String dayaStr = JOptionPane.showInputDialog(this, "Daya Watt Baru:", String.valueOf(dev.getDayaWatt()));
        if (dayaStr == null) return;

        try {
            double dayaBaru = Double.parseDouble(dayaStr.trim());
            if (Double.isNaN(dayaBaru) || Double.isInfinite(dayaBaru) || dayaBaru <= 0) {
                JOptionPane.showMessageDialog(this, "Daya watt harus angka valid lebih dari 0.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int pilihEsensial = JOptionPane.showConfirmDialog(
                    this, "Apakah perangkat ini bersifat Esensial?", "Status Esensial", JOptionPane.YES_NO_OPTION);
            if (pilihEsensial == JOptionPane.CLOSED_OPTION) return;

            dev.setNamaPerangkat(namaBaru.trim());
            dev.setDayaWatt(dayaBaru);
            dev.setEsensial(pilihEsensial == JOptionPane.YES_OPTION);

            smartHome.catatLog("Data perangkat diperbarui: " + dev.getNamaPerangkat() + " (" + dayaBaru + " W).");
            smartHome.tanganiOverloadDaya();
            refreshSemuaTampilan();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Daya watt harus berupa angka yang valid.", "Format Salah", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnUbahPerangkatActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new Mainframe().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAtur;
    private javax.swing.JButton btnError;
    private javax.swing.JButton btnHapusAturan;
    private javax.swing.JButton btnHapusDev;
    private javax.swing.JButton btnHapusRuang;
    private javax.swing.JButton btnHitungBiaya;
    private javax.swing.JButton btnJadwal;
    private javax.swing.JButton btnJalankanAuto;
    private javax.swing.JButton btnLihatJadwal;
    private javax.swing.JToggleButton btnModeHemat;
    private javax.swing.JButton btnOnOff;
    private javax.swing.JButton btnSimpan;
    private javax.swing.JButton btnTambahAturan;
    private javax.swing.JButton btnTambahDev;
    private javax.swing.JButton btnTambahRuang;
    private javax.swing.JButton btnUbahPerangkat;
    private javax.swing.JButton btnUbahRuangan;
    private javax.swing.JComboBox<String> cbCahaya;
    private javax.swing.JComboBox<String> cbPeran;
    private javax.swing.JComboBox<String> cbRuangan;
    private javax.swing.JCheckBox chkGerakan;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JTabbedPane jTabbedPane1;
    private javax.swing.JLabel lblDaya;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JPanel panelHeader;
    private javax.swing.JTable tblAturan;
    private javax.swing.JTable tblPerangkat;
    private javax.swing.JTextArea txtLog;
    private javax.swing.JTextField txtSuhu;
    // End of variables declaration//GEN-END:variables
}
