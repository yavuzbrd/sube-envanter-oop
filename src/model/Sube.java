package model;

public class Sube {
    private int id;
    private String subeAdi;
    private String sehir;

    public Sube(int id, String subeAdi, String sehir) {
        this.id = id;
        this.subeAdi = subeAdi;
        this.sehir = sehir;
    }

    public int getId() { return id; }
    public String getSubeAdi() { return subeAdi; }
    public String getSehir() { return sehir; }
}