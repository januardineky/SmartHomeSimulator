/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author Januardi Neky Putra
 */
public class User {
    private String nama;
    private String peran;

    public User(String nama, String peran) {
        this.nama = (nama != null && !nama.trim().isEmpty()) ? nama.trim() : "User";
        this.peran = (peran != null && !peran.trim().isEmpty()) ? peran.trim() : "Anggota";
    }

    public String getNama() { return nama; }
    public String getPeran() { return peran; }

    public boolean isAdministrator() {
        return "Administrator".equalsIgnoreCase(this.peran);
    }
}
