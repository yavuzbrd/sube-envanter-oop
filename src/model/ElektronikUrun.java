package model;

public class ElektronikUrun extends Urun {
    private int garantiAy;

    public ElektronikUrun(int id, int subeId, String ad, double birimFiyat, int stokAdedi, int garantiAy) {
        super(id, subeId, ad, "ELEKTRONIK", birimFiyat, stokAdedi);
        this.garantiAy = garantiAy;
    }

    @Override
    public double hesaplaSatisTutari(int adet) {
        return getBirimFiyat() * adet * 1.20;
    }

    @Override
    public String ozetBilgi() {
        return garantiAy + " Ay Garanti (%20 KDV)";
    }

    public int getGarantiAy() { return garantiAy; }
}