package model;

public abstract class Urun {
    private int id;
    private int subeId;
    private String ad;
    private String kategori;
    private double birimFiyat;
    private int stokAdedi;

    public Urun(int id, int subeId, String ad, String kategori, double birimFiyat, int stokAdedi) {
        this.id = id;
        this.subeId = subeId;
        this.ad = ad;
        this.kategori = kategori;
        this.birimFiyat = birimFiyat;
        this.stokAdedi = stokAdedi;
    }

    public abstract double hesaplaSatisTutari(int adet);
    public abstract String ozetBilgi();

    public int getId() { return id; }
    public int getSubeId() { return subeId; }
    public String getAd() { return ad; }
    public String getKategori() { return kategori; }
    public double getBirimFiyat() { return birimFiyat; }
    public int getStokAdedi() { return stokAdedi; }

    public void setStokAdedi(int stokAdedi) {
        if (stokAdedi >= 0) {
            this.stokAdedi = stokAdedi;
        }
    }
}